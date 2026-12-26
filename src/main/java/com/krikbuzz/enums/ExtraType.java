package com.krikbuzz.enums;

public enum ExtraType {
    NONE,
    WIDE,
    NO_BALL,
    BYE,
    LEG_BYE,
    PENALTY;

    public static ExtraType fromBallType(String ballType) {
        return switch (ballType) {
            case "WIDE" -> WIDE;
            case "NO_BALL" -> NO_BALL;
            case "BYE" -> BYE;
            case "LEG_BYE" -> LEG_BYE;
            case "PENALTY" -> PENALTY;
            default -> NONE;
        };
    }
}
