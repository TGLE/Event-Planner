package com.tgle.planner.notification.application.port;

import java.util.Set;

public interface EventInvitationLookup {
    Set<Long> findPendingInviteeIds(Long eventId);
}
