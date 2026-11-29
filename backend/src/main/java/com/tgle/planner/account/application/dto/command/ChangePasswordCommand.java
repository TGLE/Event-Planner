package com.tgle.planner.account.application.dto.command;

public record ChangePasswordCommand(
        String currentPassword,
        String newPassword,
        Long userId
) {
}
