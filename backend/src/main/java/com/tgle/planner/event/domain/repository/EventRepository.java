package com.tgle.planner.event.domain.repository;

import com.tgle.planner.event.application.projections.EventSummary;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.criteria.EventSearchCriteria;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.model.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EventRepository {
    Optional<Event> findById(Long id);
    Optional<Event> findByPublicId(Long publicId);
    Optional<Event> findLockedByPublicId(Long publicId);
    List<Long> findPurgeCandidatePublicIds(Instant cutoff, int limit);
    Page<EventSummary> findOrganizerEvents(Long organizerId, EventSearchCriteria criteria, Pageable pageable);
    Page<PublicEventSummary> findPublicEvents(PublicEventSearchCriteria criteria, Pageable pageable);
    Page<PublicEventSummary> findPublicEvents(Long organizerId, PublicEventSearchCriteria criteria, Pageable pageable);
    int finishExpiredEvents(EventStatus finishedStatus, EventStatus publishedStatus, EventState state, Instant now);
    void delete(Event event);
    Event save(Event event);
    List<Event> saveAll(List<Event> events);
}
