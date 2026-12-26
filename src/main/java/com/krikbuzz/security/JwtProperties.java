package com.krikbuzz.security;

import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "krikbuzz.jwt")
@Validated
public record JwtProperties(@NotBlank String secret, @NotNull Duration expiration) {
}
