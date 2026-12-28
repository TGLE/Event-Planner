package com.tgle.planner.token.factory;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.token.domain.TokenStatus;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.token.infrastructure.persistence.TokenEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

public final class TokenTestFactory {

    private TokenTestFactory() {}

    public static TokenEntity createActiveToken(String tokenValue, UserEntity user, TokenType type) {
        return activeBuilder(tokenValue, user, type).build();
    }

    public static TokenEntity createExpiredToken(String tokenValue, UserEntity user, TokenType type) {
        return expiredBuilder(tokenValue, user, type).build();
    }

    public static TokenEntity.TokenEntityBuilder activeBuilder(String tokenValue, UserEntity user, TokenType type) {
        return defaultBuilder(
                tokenValue, TestClock.DEFAULT_NOW.plus(Duration.ofHours(1)), TokenStatus.ACTIVE, type, user);
    }

    public static TokenEntity.TokenEntityBuilder expiredBuilder(String tokenValue, UserEntity user, TokenType type) {
        return defaultBuilder(
                tokenValue, TestClock.DEFAULT_NOW.minus(Duration.ofHours(1)), TokenStatus.ACTIVE, type, user);
    }

    public static TokenEntity.TokenEntityBuilder defaultBuilder(
            String tokenValue, Instant expiresAt, TokenStatus status, TokenType type, UserEntity user
    ) {
        return TokenEntity.builder()
                .tokenValue(tokenValue)
                .expiresAt(expiresAt)
                .status(status)
                .type(type)
                .user(user)
                .payload(Map.of());
    }
}
