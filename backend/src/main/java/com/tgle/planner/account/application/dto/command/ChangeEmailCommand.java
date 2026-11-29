package com.tgle.planner.account.application.dto.command;

public record ChangeEmailCommand(
        String newEmail,
        String currentPassword,
        Long userId
) {
}
