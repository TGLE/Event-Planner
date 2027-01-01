package com.tgle.planner.bookmark.infrastructure.persistence.repository;

import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface BookmarkJpaRepository extends JpaRepository<BookmarkEntity, Long>,
        JpaSpecificationExecutor<BookmarkEntity> {
    Optional<BookmarkEntity> findByEventIdAndUserId(Long eventId, Long userId);
    boolean existsByEventIdAndUserId(Long eventId, Long userId);

    @Query("""
            SELECT b.event.id FROM BookmarkEntity b
            WHERE b.user.id = :userId AND b.event.id IN :eventIds
            """)
    Set<Long> findBookmarkEventIdsByUserId(
            @Param("userId") Long userId,
            @Param("eventIds") Collection<Long> eventIds
    );

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO event_bookmarks (event_id, user_id, created_at, updated_at)
            VALUES (:eventId, :userId, :now, :now)
            """, nativeQuery = true)
    void insertIfAbsent(
            @Param("eventId") Long eventId,
            @Param("userId") Long userId,
            @Param("now")Instant now
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM BookmarkEntity b WHERE b.event.id = :eventId AND b.user.id = :userId")
    void deleteByEventIdAndUserId(
            @Param("eventId") Long eventId,
            @Param("userId") Long userId
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM BookmarkEntity b WHERE b.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
}
