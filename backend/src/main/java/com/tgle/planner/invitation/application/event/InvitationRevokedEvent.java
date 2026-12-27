package com.tgle.planner.invitation.application.event;

public record InvitationRevokedEvent(
        Long eventPublicId,
        String eventTitle,
        Long inviteeId
) {
}
