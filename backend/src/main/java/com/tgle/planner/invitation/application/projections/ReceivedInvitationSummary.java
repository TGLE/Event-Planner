package com.tgle.planner.invitation.application.projections;

import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;

import java.time.Instant;

public record ReceivedInvitationSummary(
        Long eventPublicId,
        String eventTitle,
        String eventLocation,
        Instant eventStartTime,
        Instant eventEndTime,
        EventStatus eventStatus,
        Long organizerPublicId,
        String organizerFirstName,
        String organizerLastName,
        String message,
        InvitationStatus invitationStatus,
        Instant expiresAt,
        Instant invitedAt
) {
}
