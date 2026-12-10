package com.tgle.planner.invitation.presentation.dto.response;

import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;

import java.time.Instant;

public record ReceivedInvitationSummaryResponse(
        InvitationStatus status,
        String message,
        Instant expiresAt,
        Instant invitedAt,
        EventPreview event,
        OrganizerPreview organizer
) {
    public record EventPreview(
            Long publicId,
            String title,
            String location,
            Instant startTime,
            Instant endTime,
            EventStatus status
    ) {
    }
    public record OrganizerPreview(
            Long publicId,
            String firstName,
            String lastName
    ) {
    }
}
