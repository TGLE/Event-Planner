package com.tgle.planner.event.application.service;

import com.tgle.planner.event.application.dto.PublicEventSummaryView;
import com.tgle.planner.event.infrastructure.persistence.projections.PublicEventSummary;
import com.tgle.planner.event.presentation.search.PublicEventSearchCriteria;
import com.tgle.planner.user.application.service.UserService;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserEventService {

    private final UserService userService;
    private final EventService eventService;

    @Transactional(readOnly = true)
    public Page<PublicEventSummaryView> getUserEvents(
            Long userPublicId,
            PublicEventSearchCriteria criteria,
            Pageable pageable,
            @Nullable Long userId
    ) {
        User organizer = userService.getPublicProfile(userPublicId, userId);
        return eventService.getPublicEvents(organizer.getId(), criteria, pageable, userId);
    }
}
