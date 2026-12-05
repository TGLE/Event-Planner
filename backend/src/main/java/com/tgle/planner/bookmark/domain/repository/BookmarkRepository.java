package com.tgle.planner.bookmark.domain.repository;

import com.tgle.planner.bookmark.domain.model.Bookmark;

import java.util.List;

public interface BookmarkRepository {
    Bookmark save(Bookmark bookmark);
    List<Bookmark> saveAll(List<Bookmark> bookmarks);
}
