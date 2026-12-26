package com.krikbuzz.dto;

import com.krikbuzz.entity.ChatMessage;
import java.time.Instant;

public record ChatMessageResponse(String id, String userName, String message, Instant createdAt) {

    public static ChatMessageResponse from(ChatMessage chatMessage) {
        return new ChatMessageResponse(
                chatMessage.getId(),
                chatMessage.getUser().getName(),
                chatMessage.getMessage(),
                chatMessage.getCreatedAt());
    }
}
