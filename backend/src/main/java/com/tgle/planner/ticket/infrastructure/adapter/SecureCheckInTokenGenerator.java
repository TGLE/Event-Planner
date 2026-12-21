package com.tgle.planner.ticket.infrastructure.adapter;

import com.tgle.planner.ticket.application.CheckInTokenGenerator;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

@Component
public class SecureCheckInTokenGenerator implements CheckInTokenGenerator {

    private static final int TOKEN_BYTE_LENGTH = 16;
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(bytes);
        return URL_ENCODER.encodeToString(bytes);
    }
}
