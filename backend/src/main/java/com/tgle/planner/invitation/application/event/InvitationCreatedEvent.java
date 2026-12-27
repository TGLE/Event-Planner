package com.tgle.planner.invitation.application.event;

public record InvitationCreatedEvent(
        Long eventPublicId,
        String eventTitle,
        Long inviteeId
) {
}
