package com.tgle.planner.invitation.application.dto.result;

import com.tgle.planner.invitation.domain.enums.InviteeOutcome;

public record InviteeResult(
        Long userPublicId,
        InviteeOutcome outcome
) {
}
