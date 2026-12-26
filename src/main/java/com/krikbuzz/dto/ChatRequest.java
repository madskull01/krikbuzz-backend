package com.krikbuzz.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(@JsonAlias("message") @NotBlank @Size(max = 500) String text) {
}
