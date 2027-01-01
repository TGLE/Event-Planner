package com.tgle.planner.event.application.service;

import com.tgle.planner.event.EventView;
import com.tgle.planner.event.application.EventSummaryWithBookmark;
import com.tgle.planner.event.application.PublicEventSummaryWithRole;
import com.tgle.planner.event.application.dto.command.EventCreateCommand;
import com.tgle.planner.event.application.dto.command.EventImageUploadCommand;
import com.tgle.planner.event.application.dto.command.EventUpdateCommand;
import com.tgle.planner.event.application.dto.result.EventResult;
import com.tgle.planner.event.application.port.BookmarkChecker;
import com.tgle.planner.event.application.projections.EventSummary;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.EventSearchCriteria;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.domain.data.EventCreateData;
import com.tgle.planner.event.domain.data.EventUpdateData;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.event.presentation.EventMapper;
import com.tgle.planner.participant.application.EventRoleResolver;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventManagementService eventManagementService;
    private final EventLookupService eventLookupService;
    private final EventRoleResolver eventRoleResolver;
    private final BookmarkChecker bookmarkChecker;
    private final EventMapper mapper;
    private final Clock clock;

    @Transactional
    public EventResult createDraftEvent(EventCreateCommand command) {
        EventCreateData data = mapper.toData(command);
        Event event = eventManagementService.createEvent(data, command.userId(), Instant.now(clock));
        return mapper.toResult(event);
    }

    @Transactional
    public EventResult updateEvent(EventUpdateCommand command) {
        Event event = findLockedModifiableEvent(command.publicId(), command.userId());
        EventUpdateData data = mapper.toData(command);
        Event updatedEvent = eventManagementService.updateEvent(event, data, Instant.now(clock));
        return mapper.toResult(updatedEvent);
    }

    @Transactional
    public EventResult publishEvent(Long publicId, Long userId) {
        Event event = findModifiableEvent(publicId, userId);
        Event publishedEvent = eventManagementService.publishEvent(event, Instant.now(clock));
        return mapper.toResult(publishedEvent);
    }

    @Transactional
    public EventResult cancelEvent(Long publicId, Long userId) {
        Event event = findModifiableEvent(publicId, userId);
        Event cancelledEvent = eventManagementService.cancelEvent(event, Instant.now(clock));
        return mapper.toResult(cancelledEvent);
    }

    @Transactional
    public EventResult restoreEvent(Long publicId, Long userId) {
        Event event = findLockedModifiableEvent(publicId, userId);
        Event restoredEvent = eventManagementService.restoreEvent(event);
        return mapper.toResult(restoredEvent);
    }

    @Transactional
    public EventResult deleteEvent(Long publicId, Long userId) {
        Event event = findModifiableEvent(publicId, userId);
        Event deletedEvent = eventManagementService.deleteEvent(event, Instant.now(clock));
        return mapper.toResult(deletedEvent);
    }

    @Transactional
    public int finishExpiredEvents() {
        return eventManagementService.finishExpiredEvents(Instant.now(clock));
    }

    @Transactional(readOnly = true)
    public Page<EventSummaryWithBookmark> getOrganizerEvents(
            Long organizerId, EventSearchCriteria criteria, Pageable pageable
    ) {
        Page<EventSummary> page = eventLookupService.getOrganizerEvents(organizerId, criteria, pageable);
        List<Long> eventIds = page.getContent().stream().map(EventSummary::id).toList();
        Set<Long> bookmarkedIds = bookmarkChecker.findBookmarkedEventIds(organizerId, eventIds);
        return page.map(summary -> new EventSummaryWithBookmark(summary, bookmarkedIds.contains(summary.id())));
    }

    @Transactional(readOnly = true)
    public Page<PublicEventSummaryWithRole> getPublicEvents(
            PublicEventSearchCriteria criteria, Pageable pageable, @Nullable Long userId
    ) {
        Page<PublicEventSummary> page = eventLookupService.getPublicEvents(criteria, pageable);
        List<Long> eventIds = page.getContent().stream().map(PublicEventSummary::id).toList();
        Set<Long> joined = eventRoleResolver.joinedEventIds(userId, eventIds);
        Set<Long> bookmarkedIds = bookmarkChecker.findBookmarkedEventIds(userId, eventIds);
        return page.map(summary -> new PublicEventSummaryWithRole(
                summary, eventRoleResolver.resolve(summary.organizerId(), summary.id(), userId, joined),
                bookmarkedIds.contains(summary.id())));
    }

    @Transactional(readOnly = true)
    public Page<PublicEventSummaryWithRole> getPublicEvents(
            Long organizerId, PublicEventSearchCriteria criteria, Pageable pageable, @Nullable Long userId
    ) {
        Page<PublicEventSummary> page = eventLookupService.getPublicEvents(organizerId, criteria, pageable);
        List<Long> eventIds = page.getContent().stream().map(PublicEventSummary::id).toList();
        Set<Long> joined = eventRoleResolver.joinedEventIds(userId, eventIds);
        Set<Long> bookmarkedIds = bookmarkChecker.findBookmarkedEventIds(userId, eventIds);
        return page.map(summary -> new PublicEventSummaryWithRole(
                summary, eventRoleResolver.resolve(summary.organizerId(), summary.id(), userId, joined),
                bookmarkedIds.contains(summary.id())));
    }

    @Transactional(readOnly = true)
    public EventView getEvent(Long publicId, @Nullable Long userId) {
        Event event = eventLookupService.findByPublicId(publicId);
        EventRole role = eventRoleResolver.resolve(event, userId);
        event.ensureViewableBy(role);
        boolean bookmarked = bookmarkChecker.isBookmarked(event.getId(), userId);
        return new EventView(event, role, bookmarked);
    }

    @Transactional
    public void updateEventImage(EventImageUploadCommand command) {
        Event event = eventLookupService.findByPublicId(command.publicId());
        event.ensureModifiableBy(eventRoleResolver.resolve(event, command.userId()));
        event.ensureCanUpdateImage();
        eventManagementService.updateEventImage(event, command.image(), command.publicId());
    }

    @Transactional(readOnly = true)
    public Resource getEventImage(Long publicId, @Nullable Long userId) {
        Event event = eventLookupService.findByPublicId(publicId);
        event.ensureViewableBy(eventRoleResolver.resolve(event, userId));
        return eventManagementService.getEventImage(event);
    }

    @Transactional
    public Event findLockedModifiableEvent(Long publicId, Long userId) {
        Event event = eventLookupService.findLockedByPublicId(publicId);
        event.ensureModifiableBy(eventRoleResolver.resolve(event, userId));
        return event;
    }

    @Transactional(readOnly = true)
    public Event findModifiableEvent(Long publicId, Long userId) {
        Event event = eventLookupService.findByPublicId(publicId);
        event.ensureModifiableBy(eventRoleResolver.resolve(event, userId));
        return event;
    }
}
