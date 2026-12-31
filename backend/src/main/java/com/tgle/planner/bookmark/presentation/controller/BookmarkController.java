package com.tgle.planner.bookmark.presentation.controller;

import com.tgle.planner.bookmark.application.service.BookmarkService;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{publicId}/bookmark")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;

    @PutMapping
    public ResponseEntity<Void> bookmarkEvent(
            @PathVariable Long publicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        bookmarkService.bookmarkEvent(publicId, userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> unbookmarkEvent(
            @PathVariable Long publicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        bookmarkService.unbookmarkEvent(publicId, userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }
}
