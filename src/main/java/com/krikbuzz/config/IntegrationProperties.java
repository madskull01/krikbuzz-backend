package com.krikbuzz.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "krikbuzz.integrations")
@Validated
public record IntegrationProperties(
        @NotBlank String geminiApiKey,
        @NotBlank String redisHost,
        @Min(1) @Max(65535) int redisPort) {
}
