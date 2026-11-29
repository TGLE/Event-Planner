package com.tgle.planner.account.application.event;

public record PasswordChangeConfirmedEvent(
        String fullName,
        String email
) {
}
