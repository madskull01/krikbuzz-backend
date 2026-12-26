package com.krikbuzz.dto;

import com.krikbuzz.enums.ExtraType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record IngestBallRequest(
        @Positive int inningsNumber,
        @Min(0) Integer runs,
        boolean wicket,
        @Size(max = 24) String ballType,
        Boolean legalBall,
        @Size(max = 12) String teamCode,
        @Pattern(regexp = "\\d{1,3}\\.[0-5]") @Size(max = 12) String over,
        @NotBlank @Size(max = 500) String commentary,
        @Min(0) Integer batterRuns,
        @Min(0) Integer extraRuns,
        ExtraType extraType,
        @Size(max = 100) String batter,
        @Size(max = 100) String bowler) {
}
