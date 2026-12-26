package com.krikbuzz.websocket;

import com.krikbuzz.entity.BallEvent;

public record MatchBallMessage(
        String type,
        long seq,
        String matchId,
        int innings,
        int over,
        int ball,
        int runs,
        boolean wicket,
        String commentary,
        boolean legalBall,
        String ballType) {

    public static MatchBallMessage from(String matchId, BallEvent event) {
        return new MatchBallMessage(
                "ball",
                event.getSequenceNumber(),
                matchId,
                event.getInningsNumber(),
                event.getOverNumber(),
                event.getBallNumber(),
                event.getTotalRuns(),
                event.isWicket(),
                event.getCommentary(),
                event.isLegalBall(),
                event.getBallType());
    }
}
