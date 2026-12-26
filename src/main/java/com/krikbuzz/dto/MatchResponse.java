package com.krikbuzz.dto;

import com.krikbuzz.entity.MatchEntity;
import com.krikbuzz.entity.MatchInnings;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record MatchResponse(
        String id,
        String status,
        String competition,
        String venue,
        Instant startsAt,
        long lastSequence,
        CurrentInnings currentInnings,
        List<InningsResponse> innings,
        List<Object> batsmen,
        Object bowler) {

    public static MatchResponse from(MatchEntity match, long lastSequence) {
        List<InningsResponse> innings = match.getInnings().stream()
                .sorted((first, second) -> Integer.compare(first.getInningsNumber(), second.getInningsNumber()))
                .map(InningsResponse::from)
                .toList();
        MatchInnings current = match.getInnings().stream()
                .filter(item -> item.getInningsNumber() == match.getCurrentInningsNumber())
                .findFirst()
                .orElse(null);

        return new MatchResponse(
                match.getId(),
                match.getStatus().name(),
                match.getCompetition(),
                match.getVenue(),
                match.getStartsAt(),
                lastSequence,
                current == null ? null : new CurrentInnings(
                        current.getInningsNumber(),
                        current.getTarget(),
                        null,
                        null),
                innings,
                List.of(),
                null);
    }

    public record CurrentInnings(
            int number,
            Integer target,
            Integer oversRemaining,
            BigDecimal requiredRunRate) {
    }

    public record InningsResponse(
            int number,
            TeamResponse team,
            int runs,
            int wickets,
            String overs,
            BigDecimal runRate,
            Integer target) {

        private static InningsResponse from(MatchInnings innings) {
            return new InningsResponse(
                    innings.getInningsNumber(),
                    new TeamResponse(innings.getTeamCode(), innings.getTeamName(), innings.getTeamCode()),
                    innings.getRuns(),
                    innings.getWickets(),
                    innings.getOvers(),
                    innings.getRunRate(),
                    innings.getTarget());
        }
    }

    public record TeamResponse(String id, String name, String shortName) {
    }
}
