package com.tgle.planner.event.application.port;

import java.util.Collection;
import java.util.Set;

public interface ParticipantChecker {
    boolean isJoined(Long eventId, Long userId);
    Set<Long> findJoinedEventIds(Long userId, Collection<Long> eventIds);
}
