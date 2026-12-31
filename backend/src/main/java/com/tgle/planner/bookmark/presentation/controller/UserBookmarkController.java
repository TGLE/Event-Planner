package com.tgle.planner.bookmark.presentation.controller;

import com.tgle.planner.bookmark.application.service.BookmarkService;
import com.tgle.planner.event.application.PublicEventSummaryWithRole;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.presentation.EventMapper;
import com.tgle.planner.event.presentation.dto.request.PublicEventSearchRequest;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/bookmarks")
@RequiredArgsConstructor
public class UserBookmarkController {

    private final BookmarkService bookmarkService;
    private final EventMapper mapper;

    @GetMapping
    public ResponseEntity<Page<PublicEventSummaryResponse>> getBookmarkedEvents(
            @Valid PublicEventSearchRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        PublicEventSearchCriteria criteria = mapper.toCriteria(request);
        Page<PublicEventSummaryWithRole> result = bookmarkService.getBookmarkedEvents(
                userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
