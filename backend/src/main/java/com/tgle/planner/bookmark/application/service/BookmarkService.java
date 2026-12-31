package com.tgle.planner.bookmark.application.service;

import com.tgle.planner.bookmark.application.port.EventLookup;
import com.tgle.planner.event.application.PublicEventSummaryWithRole;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.participant.application.EventRoleResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookmarkService {

    private final EventLookup eventLookup;
    private final BookmarkManagementService bookmarkManagementService;
    private final BookmarkLookupService bookmarkLookupService;
    private final EventRoleResolver eventRoleResolver;
    private final Clock clock;

    @Transactional
    public void bookmarkEvent(Long publicId, Long userId) {
        Long eventId = eventLookup.findViewableEventId(publicId, userId);
        bookmarkManagementService.bookmarkEvent(eventId, userId, Instant.now(clock));
    }

    @Transactional
    public void unbookmarkEvent(Long publicId, Long userId) {
        Long eventId = eventLookup.findViewableEventId(publicId, userId);
        bookmarkManagementService.unbookmarkEvent(eventId, userId);
    }

    @Transactional(readOnly = true)
    public Page<PublicEventSummaryWithRole> getBookmarkedEvents(
            Long userId, PublicEventSearchCriteria criteria, Pageable pageable
    ) {
        Page<PublicEventSummary> page = bookmarkLookupService.getBookmarkedEvents(userId, criteria, pageable);
        List<Long> eventIds = page.getContent().stream().map(PublicEventSummary::id).toList();
        Set<Long> joined = eventRoleResolver.joinedEventIds(userId, eventIds);
        return page.map(summary -> new PublicEventSummaryWithRole(
                summary, eventRoleResolver.resolve(summary.organizerId(), summary.id(), userId, joined), true));
    }
}
