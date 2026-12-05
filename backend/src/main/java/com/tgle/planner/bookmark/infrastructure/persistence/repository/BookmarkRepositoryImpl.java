package com.tgle.planner.bookmark.infrastructure.persistence.repository;

import com.tgle.planner.bookmark.domain.model.Bookmark;
import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.bookmark.domain.repository.BookmarkRepository;
import com.tgle.planner.bookmark.infrastructure.persistence.mapper.BookmarkPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class BookmarkRepositoryImpl implements BookmarkRepository {

    private final BookmarkJpaRepository bookmarkJpaRepository;
    private final BookmarkPersistenceMapper mapper;

    @Override
    public Bookmark save(Bookmark bookmark) {
        if (bookmark.getId() == null) {
            BookmarkEntity entity = mapper.toJpaEntity(bookmark);
            return mapper.toDomainEntity(bookmarkJpaRepository.save(entity));
        }
        BookmarkEntity existingEntity = bookmarkJpaRepository.findById(bookmark.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bookmark"));
        mapper.updateJpaEntity(bookmark, existingEntity);
        return mapper.toDomainEntity(existingEntity);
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
