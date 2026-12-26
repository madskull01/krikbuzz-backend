package com.krikbuzz.websocket;

public record MatchCommentaryMessage(String type, long seq, String matchId, String commentary) {
}
