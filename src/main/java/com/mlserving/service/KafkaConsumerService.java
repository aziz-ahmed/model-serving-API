package com.mlserving.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mlserving.model.PredictionRequest;
import com.mlserving.model.PredictionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final ModelInferenceService inferenceService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "ml-inference-requests", groupId = "ml-serving-group")
    public void consumePredictionRequest(String message) {
        try {
            log.info("Consumed message from Kafka: {}", message);
            PredictionRequest request = objectMapper.readValue(message, PredictionRequest.class);

            // Run inference
            PredictionResponse response = inferenceService.predict(request);
            response.setSource("async");

            // In production, you'd publish the response to an output topic
            // or store it in Redis/DB for polling by the client
            log.info("Async inference complete | requestId={} | predictedClass={}",
                    response.getRequestId(), response.getPredictedClass());

        } catch (Exception e) {
            log.error("Failed to process Kafka message: {}", e.getMessage(), e);
        }
    }
}
