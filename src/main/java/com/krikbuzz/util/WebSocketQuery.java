package com.krikbuzz.util;

import java.net.URI;
import org.springframework.web.util.UriComponentsBuilder;

public final class WebSocketQuery {

    private WebSocketQuery() {
    }

    public static String get(URI uri, String name) {
        if (uri == null) {
            throw new IllegalArgumentException("WebSocket URI is required.");
        }
        String value = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing WebSocket query parameter: " + name);
        }
        return value;
    }

    public static long getNonNegativeLong(URI uri, String name, long defaultValue) {
        if (uri == null) {
            return defaultValue;
        }
        String value = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst(name);
        if (value == null) {
            return defaultValue;
        }
        try {
            long parsed = Long.parseLong(value);
            if (parsed < 0) {
                throw new IllegalArgumentException("The " + name + " parameter must not be negative.");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("The " + name + " parameter must be a whole number.", exception);
        }
    }
}
