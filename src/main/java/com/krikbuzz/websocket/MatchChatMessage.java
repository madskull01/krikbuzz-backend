package com.krikbuzz.websocket;

import com.krikbuzz.dto.ChatMessageResponse;
import java.time.Instant;

public record MatchChatMessage(
        String type,
        String id,
        String matchId,
        String userName,
        String text,
        Instant createdAt) {

    public static MatchChatMessage from(String matchId, ChatMessageResponse message) {
        return new MatchChatMessage(
                "chat",
                message.id(),
                matchId,
                message.userName(),
                message.message(),
                message.createdAt());
    }
}
