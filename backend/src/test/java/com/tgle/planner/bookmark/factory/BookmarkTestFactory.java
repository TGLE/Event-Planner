package com.tgle.planner.bookmark.factory;

import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

public final class BookmarkTestFactory {

    private BookmarkTestFactory() {}

    public static BookmarkEntity createDefault(EventEntity event, UserEntity user) {
        return defaultBuilder(event, user).build();
    }

    public static BookmarkEntity.BookmarkEntityBuilder defaultBuilder(EventEntity event, UserEntity user) {
        return BookmarkEntity.builder()
                .event(event)
                .user(user);
    }
}
