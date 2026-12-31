package com.tgle.planner.participant.presentation.dto.response;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.enums.EventStatus;

import java.time.Instant;

public record ParticipationSummaryResponse(
        Long eventPublicId,
        String title,
        String location,
        String imageUrl,
        Instant startTime,
        Instant endTime,
        EventEntryType entryType,
        EventStatus status,
        Instant joinedAt,
        EventRole viewerRole,
        boolean bookmarked
) {
}
