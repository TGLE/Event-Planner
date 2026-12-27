package com.tgle.planner.notification.application.port;

import java.util.Set;

public interface EventParticipantLookup {
    Set<Long> findJoinedUserIds(Long eventId);
}
