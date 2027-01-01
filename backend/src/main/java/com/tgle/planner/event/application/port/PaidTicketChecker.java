package com.tgle.planner.event.application.port;

public interface PaidTicketChecker {
    boolean existsPaidForEvent(Long eventId);
}
