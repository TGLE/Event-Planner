package com.tgle.planner.bookmark.infrastructure.persistence.projections;

import com.tgle.planner.event.domain.enums.EventEntryType;

import java.time.Instant;

public record BookmarkedEventSummaryView(
        Long eventId,
        Long eventPublicId,
        Long eventOrganizerId,
        String eventTitle,
        String eventLocation,
        String eventImagePath,
        Instant eventStartTime,
        Instant eventEndTime,
        EventEntryType eventEntryType,
        Instant eventDatesPublishedAt
) {
}
