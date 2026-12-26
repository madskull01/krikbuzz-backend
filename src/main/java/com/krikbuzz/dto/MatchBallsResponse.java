package com.krikbuzz.dto;

import com.krikbuzz.entity.BallEvent;
import java.util.List;

public record MatchBallsResponse(List<Ball> balls) {

    public MatchBallsResponse {
        balls = List.copyOf(balls);
    }

    public static MatchBallsResponse from(List<BallEvent> events) {
        return new MatchBallsResponse(events.stream()
                .map(event -> new Ball(
                        event.getSequenceNumber(),
                        event.getInningsNumber(),
                        event.getOverNumber(),
                        event.getBallNumber(),
                        event.getTotalRuns(),
                        event.isWicket(),
                        event.getCommentary(),
                        event.isLegalBall(),
                        event.getBallType()))
                .toList());
    }

    public record Ball(
            long seq,
            int innings,
            int over,
            int ball,
            int runs,
            boolean wicket,
            String commentary,
            boolean legalBall,
            String ballType) {
    }
}
