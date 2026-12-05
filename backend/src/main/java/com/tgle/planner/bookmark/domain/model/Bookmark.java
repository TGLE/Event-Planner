package com.tgle.planner.bookmark.domain.model;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@Builder(toBuilder = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Bookmark {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long userId;
    private final Long eventId;

    public static Bookmark create(
            Long userId,
            Long eventId
    ) {
        return Bookmark.builder()
                .userId(userId)
                .eventId(eventId)
                .build();
    }
}
