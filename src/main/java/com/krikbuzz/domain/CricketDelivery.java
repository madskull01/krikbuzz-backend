package com.krikbuzz.domain;

import com.krikbuzz.enums.ExtraType;
import java.util.Objects;

public record CricketDelivery(
        int batterRuns,
        int extraRuns,
        boolean wicket,
        ExtraType extraType,
        Boolean legalBall) {

    public CricketDelivery {
        if (batterRuns < 0 || extraRuns < 0) {
            throw new IllegalArgumentException("Batter runs and extra runs cannot be negative.");
        }
        Objects.requireNonNull(extraType, "Extra type is required.");
        if (extraType == ExtraType.NONE && extraRuns != 0) {
            throw new IllegalArgumentException("Extra runs require an extra type.");
        }
        if ((extraType == ExtraType.WIDE || extraType == ExtraType.NO_BALL) && extraRuns < 1) {
            throw new IllegalArgumentException("Wides and no-balls must include at least one extra run.");
        }
        if ((extraType == ExtraType.WIDE || extraType == ExtraType.BYE
                || extraType == ExtraType.LEG_BYE || extraType == ExtraType.PENALTY)
                && batterRuns != 0) {
            throw new IllegalArgumentException("This extra type cannot include batter runs.");
        }
    }

    public int totalRuns() {
        return batterRuns + extraRuns;
    }

    public boolean isLegalDelivery() {
        return switch (extraType) {
            case WIDE, NO_BALL, PENALTY -> false;
            case BYE, LEG_BYE -> true;
            case NONE -> legalBall == null || legalBall;
        };
    }

    public int bowlerRunsConceded() {
        return batterRuns + switch (extraType) {
            case WIDE, NO_BALL -> extraRuns;
            case NONE, BYE, LEG_BYE, PENALTY -> 0;
        };
    }
}
