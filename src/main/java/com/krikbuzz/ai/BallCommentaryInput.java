package com.krikbuzz.ai;

import com.krikbuzz.entity.BallEvent;

public record BallCommentaryInput(
        String matchId,
        long sequence,
        int innings,
        int over,
        int ball,
        int runs,
        boolean wicket,
        boolean legalBall,
        String ballType) {

    public static BallCommentaryInput from(String matchId, BallEvent event) {
        return new BallCommentaryInput(
                matchId,
                event.getSequenceNumber(),
                event.getInningsNumber(),
                event.getOverNumber(),
                event.getBallNumber(),
                event.getTotalRuns(),
                event.isWicket(),
                event.isLegalBall(),
                event.getBallType());
    }
}
