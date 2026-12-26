package com.krikbuzz.service;

import com.krikbuzz.exception.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class ChatRateLimiter {

    private static final int MAX_MESSAGES = 5;
    private static final Duration WINDOW = Duration.ofSeconds(10);
    private final ConcurrentHashMap<String, ArrayDeque<Instant>> recentMessages = new ConcurrentHashMap<>();

    public void check(String matchId, String userId) {
        String key = matchId + ":" + userId;
        Instant now = Instant.now();
        Instant cutoff = now.minus(WINDOW);
        AtomicBoolean limited = new AtomicBoolean();
        recentMessages.compute(key, (ignored, timestamps) -> {
            ArrayDeque<Instant> recent = timestamps == null ? new ArrayDeque<>() : timestamps;
            while (!recent.isEmpty() && !recent.peekFirst().isAfter(cutoff)) {
                recent.removeFirst();
            }
            if (recent.size() >= MAX_MESSAGES) {
                limited.set(true);
                return recent;
            }
            recent.addLast(now);
            return recent;
        });

        if (limited.get()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Chat is limited to five messages every ten seconds.");
        }
    }
}
