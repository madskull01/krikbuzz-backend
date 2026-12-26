package com.krikbuzz.dto;

import com.krikbuzz.entity.BallEvent;
import com.krikbuzz.entity.MatchInnings;
import java.math.BigDecimal;

public record BallEventResponse(long seq, String type, Ball ball, Score score) {

    public static BallEventResponse from(BallEvent event, MatchInnings innings) {
        return new BallEventResponse(
                event.getSequenceNumber(),
                "BALL",
                new Ball(
                        event.getId(),
                        event.getOverLabel(),
                        event.getRunsScored(),
                        event.isWicket(),
                        event.getBallType(),
                        event.isLegalBall(),
                        event.getCommentary()),
                innings == null ? null : new Score(
                        innings.getRuns(),
                        innings.getWickets(),
                        innings.getOvers(),
                        innings.getRunRate()));
    }

    public record Ball(
            String id,
            String over,
            int runs,
            boolean wicket,
            String ballType,
            boolean legalBall,
            String summary) {
    }

    public record Score(int runs, int wickets, String overs, BigDecimal runRate) {
    }
}
