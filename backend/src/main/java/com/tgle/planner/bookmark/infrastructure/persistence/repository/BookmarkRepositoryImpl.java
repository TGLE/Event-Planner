package com.tgle.planner.bookmark.infrastructure.persistence.repository;

import com.tgle.planner.bookmark.domain.model.Bookmark;
import com.tgle.planner.bookmark.domain.repository.BookmarkRepository;
import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.bookmark.infrastructure.persistence.mapper.BookmarkPersistenceMapper;
import com.tgle.planner.bookmark.infrastructure.persistence.projections.BookmarkedEventSummaryView;
import com.tgle.planner.bookmark.infrastructure.persistence.specifications.BookmarkSpecifications;
import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class BookmarkRepositoryImpl implements BookmarkRepository {

    private final BookmarkJpaRepository bookmarkJpaRepository;
    private final BookmarkPersistenceMapper mapper;

    @Override
    public Optional<Bookmark> findByEventIdAndUserId(Long eventId, Long userId) {
        return bookmarkJpaRepository.findByEventIdAndUserId(eventId, userId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Page<PublicEventSummary> findBookmarkedEvents(
            Long userId, PublicEventSearchCriteria criteria, Pageable pageable
    ) {
        Specification<BookmarkEntity> specification = BookmarkSpecifications.filter(userId, criteria);
        return bookmarkJpaRepository.findBy(specification, query -> query
                .as(BookmarkedEventSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public Set<Long> findBookmarkEventIdsByUserId(Long userId, Collection<Long> eventIds) {
        return bookmarkJpaRepository.findBookmarkEventIdsByUserId(userId, eventIds);
    }

    @Override
    public boolean existsByEventIdAndUserId(Long eventId, Long userId) {
        return bookmarkJpaRepository.existsByEventIdAndUserId(eventId, userId);
    }

    @Override
    public void saveIfAbsent(Bookmark bookmark, Instant now) {
        bookmarkJpaRepository.insertIfAbsent(bookmark.getEventId(), bookmark.getUserId(), now);
    }

    @Override
    public void deleteByEventIdAndUserId(Long eventId, Long userId) {
        bookmarkJpaRepository.deleteByEventIdAndUserId(eventId, userId);
    }

    @Override
    public List<Bookmark> saveAll(List<Bookmark> bookmarks) {
        Set<Long> existingIds = new HashSet<>();

        for (Bookmark bookmark : bookmarks) {
            if (bookmark.getId() == null) {
                continue;
            }

            if (!existingIds.add(bookmark.getId())) {
                throw new IllegalArgumentException("Duplicate bookmark id found: " + bookmark.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<BookmarkEntity> entities = mapper.toJpaEntityList(bookmarks);
            return mapper.toDomainEntityList(bookmarkJpaRepository.saveAll(entities));
        }

        Map<Long, BookmarkEntity> existingEntities = bookmarkJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(BookmarkEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Bookmark", "ids", missingIds);
        }

        List<BookmarkEntity> entities = new ArrayList<>(bookmarks.size());
        for (Bookmark bookmark : bookmarks) {
            if (bookmark.getId() == null) {
                entities.add(mapper.toJpaEntity(bookmark));
                continue;
            }
            BookmarkEntity existing = existingEntities.get(bookmark.getId());
            mapper.updateJpaEntity(bookmark, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(bookmarkJpaRepository.saveAll(entities));
    }
}
