package com.tgle.planner.invitation.infrastructure.persistence.projections;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

public record SentInvitationSummaryView(
        Long inviteePublicId,
        String inviteeFirstName,
        String inviteeLastName,
        InvitationStatus status,
        String message,
        Instant expiresAt,
        Instant createdAt,
        @Nullable Instant respondedAt
) {
}
