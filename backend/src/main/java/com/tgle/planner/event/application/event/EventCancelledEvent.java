package com.tgle.planner.event.application.event;

public record EventCancelledEvent(
        Long eventId,
        Long eventPublicId,
        String title
) {
}
