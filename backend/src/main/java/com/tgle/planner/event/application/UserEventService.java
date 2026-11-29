package com.tgle.planner.event.application;

import com.tgle.planner.event.application.service.EventLookupService;
import com.tgle.planner.event.infrastructure.persistence.projections.PublicEventSummary;
import com.tgle.planner.event.presentation.search.PublicEventSearchCriteria;
import com.tgle.planner.user.application.service.UserService;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserEventService {

    private final UserService userService;
    private final EventLookupService eventLookupService;

    @Transactional(readOnly = true)
    public Page<PublicEventSummary> getUserEvents(
            Long userPublicId,
            UserPrincipal userPrincipal,
            PublicEventSearchCriteria criteria,
            Pageable pageable
    ) {
        User organizer = userService.getPublicProfile(userPublicId, userPrincipal);
        return eventLookupService.findPublicEvents(organizer.getId(), criteria, pageable);
    }
}
