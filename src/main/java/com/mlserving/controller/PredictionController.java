package com.mlserving.controller;

import com.mlserving.model.PredictionRequest;
import com.mlserving.model.PredictionResponse;
import com.mlserving.service.ModelInferenceService;
import com.mlserving.service.KafkaProducerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PredictionController {

    private final ModelInferenceService inferenceService;
    private final KafkaProducerService kafkaProducerService;

    /**
     * Synchronous prediction endpoint.
     * Validates input, runs inference, returns result immediately.
     */
    @PostMapping("/predict")
    public ResponseEntity<PredictionResponse> predict(@Valid @RequestBody PredictionRequest request) {
        log.info("Received sync prediction request | requestId={} | features={}",
                request.getRequestId(), request.getFeatures().size());
        PredictionResponse response = inferenceService.predict(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Async prediction endpoint.
     * Publishes request to Kafka; consumer handles inference.
     */
    @PostMapping("/predict/async")
    public ResponseEntity<Map<String, String>> predictAsync(@Valid @RequestBody PredictionRequest request) {
        log.info("Received async prediction request | requestId={}", request.getRequestId());
        kafkaProducerService.publishPredictionRequest(request);
        return ResponseEntity.accepted().body(Map.of(
                "status", "queued",
                "requestId", request.getRequestId() != null ? request.getRequestId() : "auto-assigned",
                "message", "Your request is being processed asynchronously via Kafka."
        ));
    }

    /**
     * Health check for the model itself (beyond Spring Actuator).
     */
    @GetMapping("/model/info")
    public ResponseEntity<Map<String, String>> modelInfo() {
        return ResponseEntity.ok(Map.of(
                "status", "loaded",
                "version", "1.0.0",
                "framework", "ONNX Runtime",
                "endpoint", "/api/v1/predict"
        ));
    }
}
