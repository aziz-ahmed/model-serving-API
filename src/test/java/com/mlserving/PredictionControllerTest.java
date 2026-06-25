package com.mlserving;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mlserving.controller.PredictionController;
import com.mlserving.model.PredictionRequest;
import com.mlserving.model.PredictionResponse;
import com.mlserving.service.KafkaProducerService;
import com.mlserving.service.ModelInferenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PredictionController.class)
class PredictionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ModelInferenceService inferenceService;

    @MockBean
    private KafkaProducerService kafkaProducerService;

    @Test
    void predictReturns200WithValidRequest() throws Exception {
        PredictionRequest request = new PredictionRequest(
                List.of(5.1f, 3.5f, 1.4f, 0.2f),
                "test-001",
                null
        );

        PredictionResponse mockResponse = PredictionResponse.builder()
                .requestId("test-001")
                .probabilities(List.of(0.97f, 0.02f, 0.01f))
                .predictedClass(0)
                .modelVersion("1.0.0")
                .latencyMs(12)
                .timestamp(Instant.now())
                .source("sync")
                .build();

        when(inferenceService.predict(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("test-001"))
                .andExpect(jsonPath("$.predictedClass").value(0))
                .andExpect(jsonPath("$.modelVersion").value("1.0.0"));
    }

    @Test
    void predictReturns400WithEmptyFeatures() throws Exception {
        PredictionRequest request = new PredictionRequest(List.of(), "bad-req", null);

        mockMvc.perform(post("/api/v1/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.features").exists());
    }
}
