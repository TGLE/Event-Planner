package com.tgle.planner.event.presentation.dto.response;

import com.tgle.planner.event.domain.enums.*;

import java.time.Instant;

public record EventResponse(
        Long publicId,
        String title,
        String location,
        String description,
        String imageUrl,
        Instant startTime,
        Instant endTime,
        Integer capacity,
        EventVisibility visibility,
        EventEntryType entryType,
        EventStatus status,
        EventState state,
        EventDatesResponse dates,
        EventRole viewerRole,
        boolean bookmarked
) {
    public record EventDatesResponse(
            Instant publishedAt,
            Instant finishedAt,
            Instant cancelledAt,
            Instant deletedAt
    ) {
    }
}
