package com.krikbuzz.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record InningsScore(
        int inningsNumber,
        int totalRuns,
        int wickets,
        int legalBalls,
        int batterRuns,
        int bowlerRunsConceded,
        int extras,
        int wideRuns,
        int noBallRuns,
        int byeRuns,
        int legByeRuns,
        int penaltyRuns) {

    public InningsScore {
        if (inningsNumber < 1
                || totalRuns < 0
                || wickets < 0
                || legalBalls < 0
                || batterRuns < 0
                || bowlerRunsConceded < 0
                || extras < 0
                || wideRuns < 0
                || noBallRuns < 0
                || byeRuns < 0
                || legByeRuns < 0
                || penaltyRuns < 0) {
            throw new IllegalArgumentException("Innings score values must be non-negative.");
        }
        if (wickets > 10 || totalRuns != batterRuns + extras) {
            throw new IllegalArgumentException("Innings score totals are inconsistent.");
        }
    }

    public static InningsScore empty(int inningsNumber) {
        return new InningsScore(inningsNumber, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    public int completedOvers() {
        return legalBalls / 6;
    }

    public int ballsInCurrentOver() {
        return legalBalls % 6;
    }

    public String overs() {
        return completedOvers() + "." + ballsInCurrentOver();
    }

    public BigDecimal currentRunRate() {
        if (legalBalls == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(totalRuns)
                .multiply(BigDecimal.valueOf(6))
                .divide(BigDecimal.valueOf(legalBalls), 2, RoundingMode.HALF_UP);
    }
}
