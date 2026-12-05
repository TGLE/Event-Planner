package com.tgle.planner.bookmark.infrastructure.persistence.repository;

import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookmarkJpaRepository extends JpaRepository<BookmarkEntity, Long> {
}
