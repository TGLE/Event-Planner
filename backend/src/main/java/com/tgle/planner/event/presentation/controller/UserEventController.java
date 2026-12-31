package com.tgle.planner.event.presentation.controller;

import com.tgle.planner.event.application.EventSummaryWithBookmark;
import com.tgle.planner.event.application.service.EventService;
import com.tgle.planner.event.domain.criteria.EventSearchCriteria;
import com.tgle.planner.event.presentation.EventMapper;
import com.tgle.planner.event.presentation.dto.request.EventSearchRequest;
import com.tgle.planner.event.presentation.dto.response.EventSummaryResponse;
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
@RequestMapping("/api/v1/me/events")
@RequiredArgsConstructor
public class UserEventController {

    private final EventService eventService;
    private final EventMapper mapper;

    @GetMapping
    public ResponseEntity<Page<EventSummaryResponse>> getOrganizerEvents(
            @Valid EventSearchRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        EventSearchCriteria criteria = mapper.toCriteria(request);
        Page<EventSummaryWithBookmark> result = eventService.getOrganizerEvents(
                userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
