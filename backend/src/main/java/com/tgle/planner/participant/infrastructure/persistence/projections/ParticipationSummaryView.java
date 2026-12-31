package com.tgle.planner.participant.infrastructure.persistence.projections;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventStatus;

import java.time.Instant;

public record ParticipationSummaryView(
        Long eventId,
        Long eventPublicId,
        String eventTitle,
        String eventLocation,
        String eventImagePath,
        Instant eventStartTime,
        Instant eventEndTime,
        EventEntryType eventEntryType,
        EventStatus eventStatus,
        Instant createdAt
) {
}
