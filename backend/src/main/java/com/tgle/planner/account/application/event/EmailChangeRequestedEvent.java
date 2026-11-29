package com.tgle.planner.account.application.event;

public record EmailChangeRequestedEvent(
        String fullName,
        String newEmail,
        String token
) {
}
