package com.tgle.planner.invitation.application.dto.result;

import java.util.List;

public record InvitationBatchResult(
        List<InviteeResult> results
) {
}
