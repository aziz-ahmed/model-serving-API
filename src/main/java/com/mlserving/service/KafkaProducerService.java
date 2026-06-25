package com.mlserving.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mlserving.model.PredictionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProducerService {

    private static final String TOPIC = "ml-inference-requests";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishPredictionRequest(PredictionRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            kafkaTemplate.send(TOPIC, request.getRequestId(), payload);
            log.info("Published prediction request to Kafka | topic={} | requestId={}",
                    TOPIC, request.getRequestId());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize prediction request: {}", e.getMessage());
            throw new RuntimeException("Serialization failed", e);
        }
    }
}
