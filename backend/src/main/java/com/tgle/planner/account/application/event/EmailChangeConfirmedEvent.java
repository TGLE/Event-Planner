package com.tgle.planner.account.application.event;

public record EmailChangeConfirmedEvent(
        String fullName,
        String currentEmail,
        String newEmail
) {
}
