package com.tgle.planner.bookmark.application.service;

import com.tgle.planner.bookmark.domain.model.Bookmark;
import com.tgle.planner.bookmark.domain.repository.BookmarkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class BookmarkManagementService {

    private final BookmarkRepository bookmarkRepository;

    @Transactional
    public void bookmarkEvent(Long eventId, Long userId, Instant now) {
        Bookmark bookmark = Bookmark.create(eventId, userId);
        bookmarkRepository.saveIfAbsent(bookmark, now);
    }

    @Transactional
    public void unbookmarkEvent(Long eventId, Long userId) {
        bookmarkRepository.deleteByEventIdAndUserId(eventId, userId);
    }
}
