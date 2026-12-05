package com.tgle.planner.participant.presentation.dto.response;

import com.tgle.planner.participant.domain.enums.ParticipantStatus;

public record ParticipantResponse(
        Long eventPublicId,
        ParticipantStatus status
) {
}
