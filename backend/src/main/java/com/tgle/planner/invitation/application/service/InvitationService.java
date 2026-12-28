package com.tgle.planner.invitation.application.service;

import com.tgle.planner.event.application.service.EventLookupService;
import com.tgle.planner.event.application.service.EventService;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.invitation.application.dto.command.InviteCommand;
import com.tgle.planner.invitation.application.dto.result.InvitationBatchResult;
import com.tgle.planner.invitation.application.dto.result.InvitationResult;
import com.tgle.planner.invitation.application.dto.result.InviteeResult;
import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.domain.InviteContext;
import com.tgle.planner.invitation.domain.criteria.InvitationFilterCriteria;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.participant.application.service.ParticipantLookupService;
import com.tgle.planner.participant.application.service.ParticipantService;
import com.tgle.planner.ticket.application.service.TicketService;
import com.tgle.planner.ticket.domain.TicketPurchase;
import com.tgle.planner.user.application.projections.UserIdentity;
import com.tgle.planner.user.application.service.UserLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private final InvitationManagementService invitationManagementService;
    private final InvitationLookupService invitationLookupService;
    private final EventLookupService eventLookupService;
    private final EventService eventService;
    private final ParticipantLookupService participantLookupService;
    private final ParticipantService participantService;
    private final UserLookupService userLookupService;
    private final TicketService ticketService;
    private final Clock clock;

    @Transactional
    public InvitationBatchResult invite(InviteCommand command) {
        Event event = eventService.findLockedModifiableEvent(command.eventPublicId(), command.userId());
        Instant now = Instant.now(clock);
        event.ensureAcceptsParticipants(now);

        Set<Long> requested = new LinkedHashSet<>(command.inviteePublicIds());
        Map<Long, UserIdentity> users = userLookupService.findIdentitiesByPublicIds(requested).stream()
                .collect(toMap(UserIdentity::publicId, identity()));
        Set<Long> userIds = users.values().stream().map(UserIdentity::id).collect(toSet());
        Set<Long> joinedUserIds = participantLookupService.findJoinedUserIds(event.getId(), userIds);
        Map<Long, Invitation> invitations = invitationLookupService.findByEventIdAndInviteeIds(event.getId(), userIds)
                .stream().collect(toMap(Invitation::getInviteeId, identity()));

        InviteContext context = new InviteContext(event, requested, users, joinedUserIds, invitations, now);
        List<InviteeResult> inviteeResults = invitationManagementService.invite(context, command.message());
        return new InvitationBatchResult(inviteeResults);
    }

    @Transactional
    public InvitationResult acceptInvitation(Long eventPublicId, Long inviteeId, TicketPurchase purchase) {
        Event event = eventLookupService.findActiveLockedByPublicId(eventPublicId);
        Invitation invitation = invitationLookupService.findByEventIdAndInviteeId(event.getId(), inviteeId);
        Invitation accepted = invitationManagementService.accept(invitation, Instant.now(clock));
        participantService.admit(event, inviteeId);
        ticketService.issueTicket(event, inviteeId, purchase);
        return new InvitationResult(event.getPublicId(), accepted.getStatus());
    }

    @Transactional
    public InvitationResult declineInvitation(Long eventPublicId, Long inviteeId) {
        Event event = eventLookupService.findActiveLockedByPublicId(eventPublicId);
        Invitation invitation = invitationLookupService.findByEventIdAndInviteeId(event.getId(), inviteeId);
        Invitation declined = invitationManagementService.decline(invitation, Instant.now(clock));
        return new InvitationResult(event.getPublicId(), declined.getStatus());
    }

    @Transactional
    public void revokeInvitation(Long eventPublicId, Long userId, Long inviteePublicId) {
        Event event = eventService.findLockedModifiableEvent(eventPublicId, userId);
        event.ensureNotDeleted();
        Invitation invitation = invitationLookupService.findByEventIdAndInviteePublicId(event.getId(), inviteePublicId);
        invitationManagementService.revoke(event, invitation, Instant.now(clock));
    }

    @Transactional(readOnly = true)
    public Page<ReceivedInvitationSummary> getReceivedInvitations(
            Long userId, InvitationFilterCriteria criteria, Pageable pageable
    ) {
        return invitationLookupService.getReceivedInvitations(userId, criteria, Instant.now(clock), pageable);
    }

    @Transactional(readOnly = true)
    public Page<SentInvitationSummary> getSentInvitations(
            Long eventPublicId, Long userId, InvitationFilterCriteria criteria, Pageable pageable
    ) {
        Event event = eventService.findModifiableEvent(eventPublicId, userId);
        return invitationLookupService.getSentInvitations(event.getId(), criteria, Instant.now(clock), pageable);
    }

    @Transactional
    public int cleanupOldInvitations() {
        return invitationManagementService.cleanupOldInvitations(Instant.now(clock));
    }
}
