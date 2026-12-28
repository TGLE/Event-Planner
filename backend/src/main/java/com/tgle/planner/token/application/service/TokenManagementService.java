package com.tgle.planner.token.application.service;

import com.tgle.planner.token.domain.Token;
import com.tgle.planner.token.domain.TokenRepository;
import com.tgle.planner.token.domain.TokenStatus;
import com.tgle.planner.token.domain.TokenType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenManagementService {

    private final TokenRepository tokenRepository;

    @Transactional
    public void activateToken(Token token, Instant now) {
        if (token.isActive()) {
            return;
        }
        Token activatedToken = token.activate(now);
        tokenRepository.save(activatedToken);
    }

    @Transactional
    public void revokeToken(Token token) {
        if (token.isRevoked()) {
            return;
        }
        Token revokedToken = token.revoke();
        tokenRepository.save(revokedToken);
    }

    @Transactional
    public Token useToken(Token token, Instant now) {
        Token usedToken = token.use(now);
        return tokenRepository.save(usedToken);
    }

    @Transactional
    public void revokeActiveTokensByTypeAndDeviceId(Long userId, TokenType type, String deviceId, Instant now) {
        tokenRepository.updateStatusForTokensWithDeviceId(
                userId, type, deviceId, TokenStatus.ACTIVE, TokenStatus.REVOKED, now);
    }

    @Transactional
    public void revokeActiveTokensByType(Long userId, TokenType type, Instant now) {
        tokenRepository.updateStatusForTokens(userId, type, TokenStatus.ACTIVE, TokenStatus.REVOKED, now);
    }

    @Transactional
    public int deleteExpiredTokens(Instant now) {
        return tokenRepository.deleteExpiredTokens(now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeActiveTokensByTypeAndDeviceIdOnReuse(Long userId, TokenType type, String deviceId, Instant now) {
        tokenRepository.updateStatusForTokensWithDeviceId(
                userId, type, deviceId, TokenStatus.ACTIVE, TokenStatus.REVOKED, now
        );
    }
}
