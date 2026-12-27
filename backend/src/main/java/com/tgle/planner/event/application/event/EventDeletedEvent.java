package com.tgle.planner.event.application.event;

public record EventDeletedEvent(
        Long eventId,
        Long eventPublicId,
        String title
) {
}
