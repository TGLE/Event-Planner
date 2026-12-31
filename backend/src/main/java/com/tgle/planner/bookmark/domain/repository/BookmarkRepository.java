package com.tgle.planner.bookmark.domain.repository;

import com.tgle.planner.bookmark.domain.model.Bookmark;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BookmarkRepository {
    Optional<Bookmark> findByEventIdAndUserId(Long eventId, Long userId);
    Page<PublicEventSummary> findBookmarkedEvents(Long userId, PublicEventSearchCriteria criteria, Pageable pageable);
    Set<Long> findBookmarkEventIdsByUserId(Long userId, Collection<Long> eventIds);
    boolean existsByEventIdAndUserId(Long eventId, Long userId);
    void saveIfAbsent(Bookmark bookmark, Instant now);
    void deleteByEventIdAndUserId(Long eventId, Long userId);
    List<Bookmark> saveAll(List<Bookmark> bookmarks);
}
