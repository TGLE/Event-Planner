package com.tgle.planner.event.presentation.controller;

import com.tgle.planner.event.application.dto.PublicEventSummaryView;
import com.tgle.planner.event.application.service.UserEventService;
import com.tgle.planner.event.infrastructure.persistence.projections.PublicEventSummary;
import com.tgle.planner.event.presentation.EventMapper;
import com.tgle.planner.event.presentation.dto.request.PublicEventSearchRequest;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.event.presentation.search.PublicEventSearchCriteria;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userPublicId}/events")
@RequiredArgsConstructor
public class UserEventController {

    private final UserEventService userEventService;
    private final EventMapper mapper;

    @GetMapping
    public ResponseEntity<Page<PublicEventSummaryResponse>> getUserEvents(
            @PathVariable Long userPublicId,
            @Valid PublicEventSearchRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        Long viewerId = userPrincipal != null ? userPrincipal.getId() : null;
        PublicEventSearchCriteria criteria = mapper.toCriteria(request);
        Page<PublicEventSummaryView> result = userEventService.getUserEvents(
                userPublicId, criteria, pageable, viewerId);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
