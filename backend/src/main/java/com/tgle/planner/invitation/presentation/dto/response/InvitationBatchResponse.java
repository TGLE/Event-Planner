package com.tgle.planner.invitation.presentation.dto.response;

import com.tgle.planner.invitation.domain.enums.InviteeOutcome;

import java.util.List;

public record InvitationBatchResponse(
        List<InviteeResponse> results
) {
    public record InviteeResponse(
            Long userPublicId,
            InviteeOutcome outcome
    ) {
    }
}
