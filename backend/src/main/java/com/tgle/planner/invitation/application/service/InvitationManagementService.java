package com.tgle.planner.invitation.application.service;

import com.tgle.planner.core.properties.InvitationProperties;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.invitation.application.dto.result.InviteeResult;
import com.tgle.planner.invitation.application.event.InvitationCreatedEvent;
import com.tgle.planner.invitation.application.event.InvitationRevokedEvent;
import com.tgle.planner.invitation.domain.InviteContext;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.domain.enums.InviteeOutcome;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.invitation.domain.repository.InvitationRepository;
import com.tgle.planner.user.application.projections.UserIdentity;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InvitationManagementService {

    private final InvitationRepository invitationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final InvitationProperties properties;

    @Transactional
    public List<InviteeResult> invite(InviteContext context, @Nullable String message) {
        Event event = context.event();
        Instant expiresAt = event.invitationExpiry(context.now(), properties.ttl());
        List<InviteeResult> results = new ArrayList<>();
        List<Invitation> toSave = new ArrayList<>();

        for (Long publicId : context.requestPublicIds()) {
            UserIdentity user = context.usersByPublicId().get(publicId);
            Invitation existing = user == null ? null : context.invitationsByInviteeId().get(user.id());

            InviteeOutcome skip = skipReason(event, user, existing, context);
            if (skip != null) {
                results.add(new InviteeResult(publicId, skip));
                continue;
            }
            toSave.add(existing == null
                    ? Invitation.create(event.getId(), user.id(), message, expiresAt)
                    : existing.reinvite(message, expiresAt, context.now()));
            results.add(new InviteeResult(publicId, InviteeOutcome.INVITED));
        }
        if (!toSave.isEmpty()) {
            invitationRepository.saveAll(toSave);
            toSave.forEach(invitation -> eventPublisher.publishEvent(new InvitationCreatedEvent(
                    event.getPublicId(), event.getTitle(), invitation.getInviteeId())));
        }
        return results;
    }

    public Invitation accept(Invitation invitation, Instant now) {
        return invitationRepository.save(invitation.accept(now));
    }

    public Invitation decline(Invitation invitation, Instant now) {
        return invitationRepository.save(invitation.decline(now));
    }

    public void revoke(Event event, Invitation invitation, Instant now) {
        invitation.ensureCanRevoke();
        invitationRepository.delete(invitation);
        if (invitation.isActive(now)) {
            eventPublisher.publishEvent(new InvitationRevokedEvent(
                    event.getPublicId(), event.getTitle(), invitation.getInviteeId()));
        }
    }

    public int cleanupOldInvitations(Instant now) {
        return invitationRepository.deleteOldInvitations(
                InvitationStatus.PENDING, InvitationStatus.DECLINED, now.minus(properties.retention()));
    }

    private @Nullable InviteeOutcome skipReason(
            Event event, @Nullable UserIdentity user, @Nullable Invitation existing, InviteContext context
    ) {
        if (user == null) {
            return InviteeOutcome.USER_NOT_FOUND;
        }
        if (event.isOrganizer(user.id())) {
            return InviteeOutcome.IS_ORGANIZER;
        }
        if (context.joinedUserIds().contains(user.id())) {
            return InviteeOutcome.ALREADY_PARTICIPANT;
        }
        if (existing != null && existing.isActive(context.now())) {
            return InviteeOutcome.ALREADY_INVITED;
        }
        return null;
    }
}
