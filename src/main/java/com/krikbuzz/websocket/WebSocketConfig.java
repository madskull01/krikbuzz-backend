package com.krikbuzz.websocket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchWebSocketHandler matchWebSocketHandler;
    private final String allowedOrigin;

    public WebSocketConfig(
            MatchWebSocketHandler matchWebSocketHandler,
            @Value("${krikbuzz.cors.allowed-origin}") String allowedOrigin) {
        this.matchWebSocketHandler = matchWebSocketHandler;
        this.allowedOrigin = allowedOrigin;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(matchWebSocketHandler, "/ws")
                .setAllowedOrigins(allowedOrigin);
    }
}
