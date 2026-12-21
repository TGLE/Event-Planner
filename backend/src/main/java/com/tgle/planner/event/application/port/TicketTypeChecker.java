package com.tgle.planner.event.application.port;

public interface TicketTypeChecker {
    boolean existsForEvent(Long eventId);
}
