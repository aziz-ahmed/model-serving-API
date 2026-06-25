package com.mlserving.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PredictionRequest {

    @NotNull(message = "features must not be null")
    @Size(min = 1, message = "features must contain at least one value")
    private List<Float> features;

    private String requestId;

    // Optional metadata (e.g. model version override, experiment flag)
    private Map<String, String> metadata;
}
