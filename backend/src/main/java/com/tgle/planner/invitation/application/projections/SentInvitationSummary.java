package com.tgle.planner.invitation.application.projections;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

public record SentInvitationSummary(
        Long inviteePublicId,
        String firstName,
        String lastName,
        InvitationStatus status,
        String message,
        Instant expiresAt,
        Instant invitedAt,
        @Nullable Instant respondedAt
) {
}
