package com.tgle.planner.participant.application.projections;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventStatus;

import java.time.Instant;

public record ParticipationSummary(
        Long eventId,
        Long eventPublicId,
        String title,
        String location,
        String imagePath,
        Instant startTime,
        Instant endTime,
        EventEntryType entryType,
        EventStatus status,
        Instant joinedAt
) {
}
