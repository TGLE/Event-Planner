package com.tgle.planner.event.application.event;

import com.tgle.planner.event.domain.enums.EventChange;

import java.time.Instant;
import java.util.Set;

public record EventUpdatedEvent(
        Long eventId,
        Long eventPublicId,
        String title,
        Instant startTime,
        Instant endTime,
        Set<EventChange> changes
) {
}
