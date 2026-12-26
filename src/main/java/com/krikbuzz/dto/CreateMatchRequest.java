package com.krikbuzz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateMatchRequest(
        @NotBlank @Size(max = 160) String competition,
        @NotBlank @Size(max = 200) String venue,
        @NotBlank @Size(max = 100) String homeTeamName,
        @NotBlank @Size(max = 12) String homeTeamCode,
        @NotBlank @Size(max = 100) String awayTeamName,
        @NotBlank @Size(max = 12) String awayTeamCode,
        @NotBlank @Size(max = 12) String firstBattingTeamCode,
        Instant startsAt) {
}
