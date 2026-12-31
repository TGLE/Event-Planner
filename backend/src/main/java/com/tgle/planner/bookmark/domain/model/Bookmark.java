package com.tgle.planner.bookmark.domain.model;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Bookmark {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long eventId;
    private final Long userId;
    private final Instant createdAt;

    @Builder(toBuilder = true)
    private Bookmark(Long id, Long eventId, Long userId, Instant createdAt) {
        this.id = id;
        this.eventId = Objects.requireNonNull(eventId, "Event ID must not be null");
        this.userId = Objects.requireNonNull(userId, "User ID must not be null");
        this.createdAt = createdAt;
    }

    public static Bookmark create(
            Long eventId,
            Long userId
    ) {
        return Bookmark.builder()
                .eventId(eventId)
                .userId(userId)
                .build();
    }
}
