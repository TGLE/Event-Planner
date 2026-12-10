package com.tgle.planner.invitation.infrastructure.persistence.projections;

import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;

import java.time.Instant;

public record ReceivedInvitationSummaryView(
        Long eventPublicId,
        String eventTitle,
        String eventLocation,
        Instant eventStartTime,
        Instant eventEndTime,
        EventStatus eventStatus,
        Long eventOrganizerPublicId,
        String eventOrganizerFirstName,
        String eventOrganizerLastName,
        String message,
        InvitationStatus status,
        Instant expiresAt,
        Instant createdAt
) {
}
