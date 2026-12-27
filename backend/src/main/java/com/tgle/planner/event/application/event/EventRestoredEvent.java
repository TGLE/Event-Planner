package com.tgle.planner.event.application.event;

public record EventRestoredEvent(
        Long eventId,
        Long eventPublicId,
        String title
) {
}
