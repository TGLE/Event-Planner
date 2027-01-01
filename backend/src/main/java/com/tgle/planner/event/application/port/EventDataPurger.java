package com.tgle.planner.event.application.port;

public interface EventDataPurger {
    void purgeByEventId(Long eventId);
}
