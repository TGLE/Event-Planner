package com.tgle.planner.authentication.application.dto;

public record AuthenticationResult(
        String accessToken,
        String refreshToken,
        boolean rememberMe
) {
}
