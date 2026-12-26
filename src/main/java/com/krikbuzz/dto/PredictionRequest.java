package com.krikbuzz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record PredictionRequest(
        @Min(1) int innings,
        @Min(0) int over,
        @NotBlank @Pattern(regexp = "^(0-5|6-10|11\\+)$") String bucket) {
}
