package com.krikbuzz.dto;

public record LeaderboardEntry(int rank, String userId, String name, long points) {
}
