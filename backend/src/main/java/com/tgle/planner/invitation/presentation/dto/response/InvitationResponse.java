package com.tgle.planner.invitation.presentation.dto.response;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;

public record InvitationResponse(
        Long eventPublicId,
        InvitationStatus status
) {
}
