package com.tgle.planner.bookmark.infrastructure.adapter;

import com.tgle.planner.bookmark.infrastructure.persistence.repository.BookmarkJpaRepository;
import com.tgle.planner.event.application.port.EventDataPurger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookmarkPurgeAdapter implements EventDataPurger {

    private final BookmarkJpaRepository bookmarkJpaRepository;

    @Override
    public void purgeByEventId(Long eventId) {
        bookmarkJpaRepository.deleteByEventId(eventId);
    }
}
