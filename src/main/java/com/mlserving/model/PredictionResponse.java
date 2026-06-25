package com.mlserving.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class PredictionResponse {

    private String requestId;
    private List<Float> probabilities;
    private int predictedClass;
    private String modelVersion;
    private long latencyMs;
    private Instant timestamp;
    private String source; // "sync" or "async"
}
