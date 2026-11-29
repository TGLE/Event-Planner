package com.tgle.planner.account.application.dto.command;

public record VerifyEmailChangeCommand(
        String tokenValue,
        Long userId
) {
}
