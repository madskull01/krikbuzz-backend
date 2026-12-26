package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.ai.GeminiApiClient;
import com.krikbuzz.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ChatSafetyTest {

    @Test
    void rateLimiterAllowsFiveMessagesAndRejectsTheSixth() {
        ChatRateLimiter limiter = new ChatRateLimiter();
        for (int message = 0; message < 5; message++) {
            limiter.check("demo", "fan-1");
        }

        ApiException exception = assertThrows(
                ApiException.class,
                () -> limiter.check("demo", "fan-1"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
    }

    @Test
    void moderationRejectsAbusiveMessagesWithUnprocessableEntity() {
        ChatModerationService moderation = new ChatModerationService(
                new GeminiApiClient("", new ObjectMapper()));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> moderation.validate("You are an idiot."));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
    }
}
