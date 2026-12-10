package com.tgle.planner.invitation.application.dto.result;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;

public record InvitationResult(
        Long eventPublicId,
        InvitationStatus status
) {
}
