package com.tgle.planner.bookmark.infrastructure.adapter;

import com.tgle.planner.bookmark.application.port.EventLookup;
import com.tgle.planner.event.application.service.EventLookupService;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.participant.application.EventRoleResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventLookupAdapter implements EventLookup {

    private final EventLookupService eventLookupService;
    private final EventRoleResolver eventRoleResolver;

    @Override
    public Long findViewableEventId(Long publicId, Long userId) {
        Event event = eventLookupService.findByPublicId(publicId);
        event.ensureViewableBy(eventRoleResolver.resolve(event, userId));
        event.ensureNotDeleted();
        return event.getId();
    }
}
