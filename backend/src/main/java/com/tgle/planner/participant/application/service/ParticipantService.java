package com.tgle.planner.participant.application.service;

import com.tgle.planner.event.application.port.BookmarkChecker;
import com.tgle.planner.event.application.projections.EventSummary;
import com.tgle.planner.event.application.service.EventLookupService;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.participant.application.EventRoleResolver;
import com.tgle.planner.participant.application.ParticipationSummaryWithBookmark;
import com.tgle.planner.participant.application.dto.result.ParticipantResult;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.domain.criteria.ParticipationSearchCriteria;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.presentation.ParticipantMapper;
import com.tgle.planner.ticket.application.dto.result.TicketResult;
import com.tgle.planner.ticket.application.service.TicketService;
import com.tgle.planner.ticket.domain.TicketPurchase;
import lombok.RequiredArgsConstructor;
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
public class ParticipantService {

    private final ParticipantManagementService participantManagementService;
    private final ParticipantLookupService participantLookupService;
    private final EventLookupService eventLookupService;
    private final EventRoleResolver eventRoleResolver;
    private final BookmarkChecker bookmarkChecker;
    private final TicketService ticketService;
    private final ParticipantMapper mapper;
    private final Clock clock;

    @Transactional
    public ParticipantResult joinEvent(Long eventPublicId, Long userId, TicketPurchase purchase) {
        Event event = eventLookupService.findLockedByPublicId(eventPublicId);
        Participant existing = participantLookupService.findByEventIdAndUserId(event.getId(), userId).orElse(null);
        EventRole role = eventRoleResolver.resolve(event, userId, () -> Participant.isJoined(existing));
        long joinedCount = participantLookupService.countJoined(event.getId());
        Participant joinedParticipant = participantManagementService.joinEvent(
                event, userId, role, existing, joinedCount, Instant.now(clock));
        ticketService.issueTicket(event, userId, purchase);
        return mapper.toResult(joinedParticipant, event.getPublicId());
    }

    @Transactional
    public void leaveEvent(Long eventPublicId, Long userId) {
        Event event = eventLookupService.findLockedByPublicId(eventPublicId);
        Participant existing = participantLookupService.findByEventIdAndUserId(event.getId(), userId).orElse(null);
        EventRole role = eventRoleResolver.resolve(event, userId, () -> Participant.isJoined(existing));
        participantManagementService.leaveEvent(event, role, existing);
        ticketService.voidTicketOnLeave(event.getId(), userId);
    }

    @Transactional
    public void removeParticipant(Long eventPublicId, Long userId, Long participantPublicId) {
        Event event = eventLookupService.findLockedByPublicId(eventPublicId);
        EventRole role = eventRoleResolver.resolve(event, userId);
        Participant participant = participantLookupService.findByEventIdAndUserPublicId(
                event.getId(), participantPublicId).orElse(null);
        Participant removedParticipant = participantManagementService.removeParticipant(event, role, participant);
        ticketService.voidTicket(event.getId(), removedParticipant.getUserId());
    }

    @Transactional(readOnly = true)
    public Page<ParticipantSummary> getParticipants(Long eventPublicId, Long userId, Pageable pageable) {
        Event event = eventLookupService.findByPublicId(eventPublicId);
        Participant existing = participantLookupService.findByEventIdAndUserId(event.getId(), userId).orElse(null);
        EventRole role = eventRoleResolver.resolve(event, userId, () -> Participant.isJoined(existing));
        event.ensureCanViewParticipants(role);
        return participantLookupService.findJoinedSummaries(event.getId(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<ParticipationSummaryWithBookmark> getParticipation(
            Long userId, ParticipationSearchCriteria criteria, Pageable pageable
    ) {
        Page<ParticipationSummary> page = participantLookupService.getParticipation(userId, criteria, pageable);
        List<Long> eventIds = page.getContent().stream().map(ParticipationSummary::eventId).toList();
        Set<Long> bookmarkedIds = bookmarkChecker.findBookmarkedEventIds(userId, eventIds);
        return page.map(summary -> new ParticipationSummaryWithBookmark(
                summary, bookmarkedIds.contains(summary.eventId())));
    }

    @Transactional
    public TicketResult getParticipantTicket(Long eventPublicId, Long userId) {
        Event event = eventLookupService.findByPublicId(eventPublicId);
        Participant existing = participantLookupService.findByEventIdAndUserId(event.getId(), userId).orElse(null);
        EventRole role = eventRoleResolver.resolve(event, userId, () -> Participant.isJoined(existing));
        event.ensureViewableBy(role);
        return ticketService.getActiveTicket(event.getId(), userId);
    }

    @Transactional
    public void admit(Event event, Long userId) {
        Participant existing = participantLookupService.findByEventIdAndUserId(event.getId(), userId).orElse(null);
        long joinedCount = participantLookupService.countJoined(event.getId());
        participantManagementService.admit(event, userId, existing, joinedCount, Instant.now(clock));
    }
}
