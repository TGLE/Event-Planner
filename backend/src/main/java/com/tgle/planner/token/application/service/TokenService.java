package com.tgle.planner.token.application.service;

import com.tgle.planner.core.errorhandling.exception.TokenReuseException;
import com.tgle.planner.token.domain.Token;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.token.infrastructure.component.TokenHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final Clock clock;
    private final TokenHasher tokenHasher;
    private final TokenCreationService tokenCreationService;
    private final TokenManagementService tokenManagementService;
    private final TokenLookupService tokenLookupService;

    public String issueVerificationToken(Long userId) {
        return createOneTimeToken(userId, TokenType.EMAIL_VERIFY);
    }

    public String issueResendVerificationToken(Long userId) {
        return createOneTimeToken(userId, TokenType.EMAIL_VERIFY);
    }

    @Transactional
    public String issueRefreshToken(Long userId, String deviceId, boolean rememberMe) {
        tokenManagementService.revokeActiveTokensByTypeAndDeviceId(
                userId, TokenType.REFRESH, deviceId, Instant.now(clock));
        return tokenCreationService.createRefreshToken(
                userId, deviceId, rememberMe, Map.of("rememberMe", rememberMe));
    }

    @Transactional
    public String rotateRefreshToken(Token token, String deviceId) {
        tokenManagementService.useToken(token, Instant.now(clock));
        boolean rememberMe = token.isRememberMe();
        return tokenCreationService.createRefreshToken(
                token.getUserId(), deviceId, rememberMe, Map.of("rememberMe", rememberMe));
    }

    @Transactional
    public String issuePasswordResetToken(Long userId) {
        return createOneTimeToken(userId, TokenType.PASSWORD_RESET);
    }

    @Transactional
    public String issuePasswordResetVerifiedToken(Long userId) {
        return createOneTimeToken(userId, TokenType.PASSWORD_RESET_VERIFIED);
    }

    @Transactional
    public String issueEmailChangeToken(Long userId, String pendingEmail) {
        TokenType type = TokenType.EMAIL_CHANGE;
        tokenManagementService.revokeActiveTokensByType(userId, type, Instant.now(clock));
        return tokenCreationService.createToken(userId, type, Map.of("pendingEmail", pendingEmail));
    }

    @Transactional
    public String createOneTimeToken(Long userId, TokenType type) {
        tokenManagementService.revokeActiveTokensByType(userId, type, Instant.now(clock));
        return tokenCreationService.createToken(userId, type);
    }

    @Transactional
    public void revokeAllRefreshTokens(Long userId) {
        tokenManagementService.revokeActiveTokensByType(userId, TokenType.REFRESH, Instant.now(clock));
    }

    @Transactional
    public Token validateRefreshTokenForRotation(String tokenValue, String deviceId) {
        Instant now = Instant.now(clock);
        Token token = tokenLookupService.findbyHashedToken(tokenHasher.hashToken(tokenValue), TokenType.REFRESH);
        try {
            validateRefreshToken(token, deviceId, now);
        } catch (TokenReuseException e) {
            tokenManagementService.revokeActiveTokensByTypeAndDeviceIdOnReuse(
                    token.getUserId(), TokenType.REFRESH, deviceId, now);
            throw e;
        }
        return token;
    }

    @Transactional
    public void validateAndRevokeRefreshToken(String tokenValue, String deviceId) {
        Token token = tokenLookupService.findbyHashedToken(tokenHasher.hashToken(tokenValue), TokenType.REFRESH);
        validateRefreshToken(token, deviceId, Instant.now(clock));
        tokenManagementService.revokeToken(token);
    }

    @Transactional(readOnly = true)
    public Token validatePasswordResetVerifiedToken(String tokenValue) {
        Token token = tokenLookupService.findbyHashedToken(
                tokenHasher.hashToken(tokenValue), TokenType.PASSWORD_RESET_VERIFIED);
        token.ensureActive(Instant.now(clock));
        return token;
    }

    @Transactional
    public Token verifyAndUseToken(Long userId, String tokenValue, TokenType type) {
        Token token = tokenLookupService.findbyHashedToken(userId, tokenHasher.hashToken(tokenValue), type);
        return tokenManagementService.useToken(token, Instant.now(clock));
    }

    public int deleteExpiredTokens() {
        return tokenManagementService.deleteExpiredTokens(Instant.now(clock));
    }

    private void validateRefreshToken(Token token, String deviceId, Instant now) {
        token.ensureActive(now);
        token.ensureDeviceMatches(deviceId);
    }
}
