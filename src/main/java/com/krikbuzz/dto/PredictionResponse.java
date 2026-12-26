package com.krikbuzz.dto;

public record PredictionResponse(
        String id,
        String matchId,
        int innings,
        int over,
        String bucket,
        String message) {
}
