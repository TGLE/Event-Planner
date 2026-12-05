package com.tgle.planner.participant.application.dto.result;

import com.tgle.planner.participant.domain.enums.ParticipantStatus;

public record ParticipantResult(
        Long eventPublicId,
        ParticipantStatus status
) {
}
