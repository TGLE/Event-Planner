package com.tgle.planner.bookmark.application.service;

import com.tgle.planner.bookmark.domain.repository.BookmarkRepository;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.EventSortOption;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookmarkLookupService {

    private final BookmarkRepository bookmarkRepository;

    @Transactional(readOnly = true)
    public Set<Long> findBookmarkedEventIds(Long userId, Collection<Long> eventIds) {
        if (userId == null || eventIds.isEmpty()) {
            return Set.of();
        }
        return bookmarkRepository.findBookmarkEventIdsByUserId(userId, eventIds);
    }

    @Transactional(readOnly = true)
    public boolean isBookmarked(Long eventId, Long userId) {
        return userId != null && bookmarkRepository.existsByEventIdAndUserId(eventId, userId);
    }

    @Transactional(readOnly = true)
    public Page<PublicEventSummary> getBookmarkedEvents(
            Long userId, PublicEventSearchCriteria criteria, Pageable pageable
    ) {
        Pageable sortedPageable = getSortedPageable(pageable, getSort(criteria.sortOption()));
        return bookmarkRepository.findBookmarkedEvents(userId, criteria, sortedPageable);
    }

    private Pageable getSortedPageable(Pageable pageable, Sort sort) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private Sort getSort(EventSortOption sortOption) {
        EventSortOption sort = sortOption != null ? sortOption : EventSortOption.NEWEST;
        return switch (sort) {
            case NEWEST -> Sort.by(Sort.Direction.DESC, "createdAt");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt");
        };
    }
}
