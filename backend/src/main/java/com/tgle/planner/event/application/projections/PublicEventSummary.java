package com.tgle.planner.event.application.projections;

import com.tgle.planner.event.domain.enums.EventEntryType;

import java.time.Instant;

public record PublicEventSummary(
        Long id,
        Long publicId,
        Long organizerId,
        String title,
        String location,
        String imagePath,
        Instant startTime,
        Instant endTime,
        EventEntryType entryType,
        Instant publishedAt
) {
}
