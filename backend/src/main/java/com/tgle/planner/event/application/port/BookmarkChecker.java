package com.tgle.planner.event.application.port;

import java.util.Collection;
import java.util.Set;

public interface BookmarkChecker {
    boolean isBookmarked(Long eventId, Long userId);
    Set<Long> findBookmarkedEventIds(Long userId, Collection<Long> eventIds);
}
