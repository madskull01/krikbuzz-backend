package com.krikbuzz.dto;

import com.krikbuzz.entity.AppUser;

public record AuthResponse(String token, UserSummary user) {

    public static AuthResponse from(String token, AppUser user) {
        return new AuthResponse(
                token,
                new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole().name()));
    }

    public record UserSummary(String id, String name, String email, String role) {
    }
}
