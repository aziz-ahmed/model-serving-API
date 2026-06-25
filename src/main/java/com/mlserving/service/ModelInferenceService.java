package com.mlserving.service;

import ai.onnxruntime.*;
import com.mlserving.model.PredictionRequest;
import com.mlserving.model.PredictionResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.nio.FloatBuffer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class ModelInferenceService {

    @Value("${model.path:models/model.onnx}")
    private String modelPath;

    @Value("${model.version:1.0.0}")
    private String modelVersion;

    @Value("${model.input.size:4}")
    private int inputSize;

    private OrtEnvironment environment;
    private OrtSession session;
    private final MeterRegistry meterRegistry;
    private final Timer inferenceTimer;

    public ModelInferenceService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.inferenceTimer = Timer.builder("model.inference.latency")
                .description("Time taken to run model inference")
                .register(meterRegistry);
    }

    @PostConstruct
    public void loadModel() {
        try {
            log.info("Loading ONNX model from path: {}", modelPath);
            environment = OrtEnvironment.getEnvironment();
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            session = environment.createSession(modelPath, options);
            log.info("Model loaded successfully. Input nodes: {}", session.getInputNames());
            log.info("Model output nodes: {}", session.getOutputNames());
        } catch (OrtException e) {
            log.error("Failed to load ONNX model: {}", e.getMessage());
            throw new RuntimeException("Model loading failed", e);
        }
    }

    @Cacheable(value = "predictions", key = "#request.features.toString()")
    public PredictionResponse predict(PredictionRequest request) {
        long start = System.currentTimeMillis();

        return inferenceTimer.record(() -> {
            try {
                // Build input tensor
                float[] inputArray = toFloatArray(request.getFeatures());
                long[] shape = {1, inputArray.length};
                FloatBuffer buffer = FloatBuffer.wrap(inputArray);

                OnnxTensor inputTensor = OnnxTensor.createTensor(environment, buffer, shape);
                String inputName = session.getInputNames().iterator().next();

                // Run inference
                OrtSession.Result result = session.run(Map.of(inputName, inputTensor));

                // Parse output — assumes model outputs probabilities as float array
                float[][] outputProbs = (float[][]) result.get(0).getValue();
                List<Float> probabilities = new ArrayList<>();
                int predictedClass = 0;
                float maxProb = -1f;

                for (int i = 0; i < outputProbs[0].length; i++) {
                    probabilities.add(outputProbs[0][i]);
                    if (outputProbs[0][i] > maxProb) {
                        maxProb = outputProbs[0][i];
                        predictedClass = i;
                    }
                }

                long latency = System.currentTimeMillis() - start;
                log.info("Inference complete | requestId={} | class={} | latency={}ms",
                        request.getRequestId(), predictedClass, latency);

                return PredictionResponse.builder()
                        .requestId(request.getRequestId() != null
                                ? request.getRequestId()
                                : UUID.randomUUID().toString())
                        .probabilities(probabilities)
                        .predictedClass(predictedClass)
                        .modelVersion(modelVersion)
                        .latencyMs(latency)
                        .timestamp(Instant.now())
                        .source("sync")
                        .build();

            } catch (OrtException e) {
                log.error("Inference failed: {}", e.getMessage());
                throw new RuntimeException("Inference failed", e);
            }
        });
    }

    private float[] toFloatArray(List<Float> list) {
        float[] arr = new float[list.size()];
        for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
        return arr;
    }

    @PreDestroy
    public void cleanup() {
        try {
            if (session != null) session.close();
            if (environment != null) environment.close();
            log.info("ONNX session closed.");
        } catch (OrtException e) {
            log.warn("Error closing ONNX session: {}", e.getMessage());
        }
    }
}
