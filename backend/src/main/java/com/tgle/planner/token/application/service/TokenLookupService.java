package com.tgle.planner.token.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.token.domain.Token;
import com.tgle.planner.token.domain.TokenRepository;
import com.tgle.planner.token.domain.TokenType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenLookupService {

    private final TokenRepository tokenRepository;

    @Transactional(readOnly = true)
    public Token findbyHashedToken(String hashedToken, TokenType type) {
        return tokenRepository.findByTokenValueAndType(hashedToken, type)
                .orElseThrow(() -> new ResourceNotFoundException(type.getDescription()));
    }

    @Transactional(readOnly = true)
    public Token findbyHashedToken(Long userId, String hashedToken, TokenType type) {
        return tokenRepository.findByUserIdAndTokenValueAndType(userId, hashedToken, type)
                .orElseThrow(() -> new ResourceNotFoundException(type.getDescription()));
    }

    @Transactional(readOnly = true)
    public Token findById(Long id) {
        return tokenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Token"));
    }
}
