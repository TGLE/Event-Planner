package com.tgle.planner.bookmark.infrastructure.adapter;

import com.tgle.planner.bookmark.application.service.BookmarkLookupService;
import com.tgle.planner.event.application.port.BookmarkChecker;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class BookmarkAdapter implements BookmarkChecker {

    private final BookmarkLookupService bookmarkLookupService;

    @Override
    public boolean isBookmarked(Long eventId, @Nullable Long userId) {
        return bookmarkLookupService.isBookmarked(eventId, userId);
    }

    @Override
    public Set<Long> findBookmarkedEventIds(@Nullable Long userId, Collection<Long> eventIds) {
        return bookmarkLookupService.findBookmarkedEventIds(userId, eventIds);
    }
}
