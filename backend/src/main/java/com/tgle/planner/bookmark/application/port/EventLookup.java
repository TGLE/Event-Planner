package com.tgle.planner.bookmark.application.port;

public interface EventLookup {
    Long findViewableEventId(Long publicId, Long userId);
}
