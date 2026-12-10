package com.tgle.planner.invitation.presentation.dto.response;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;

import java.time.Instant;

public record SentInvitationSummaryResponse(
        Long inviteePublicId,
        String firstName,
        String lastName,
        InvitationStatus status,
        String message,
        Instant expiresAt,
        Instant invitedAt,
        Instant respondedAt
) {
}
