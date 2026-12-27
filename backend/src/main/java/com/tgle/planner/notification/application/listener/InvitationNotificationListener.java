package com.tgle.planner.notification.application.listener;

import com.tgle.planner.invitation.application.event.InvitationCreatedEvent;
import com.tgle.planner.invitation.application.event.InvitationRevokedEvent;
import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvitationNotificationListener {

    private final NotificationManagementService notificationManagementService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleInvitationCreated(InvitationCreatedEvent event) {
        notifyInvitee(event.inviteeId(), event.eventPublicId(), new NotificationData(
                "New Invitation",
                "You have been invited to %s.".formatted(event.eventTitle()),
                NotificationType.INVITATION_RECEIVED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleInvitationRevoked(InvitationRevokedEvent event) {
        notifyInvitee(event.inviteeId(), event.eventPublicId(), new NotificationData(
                "Invitation Revoked",
                "Your invitation to %s was revoked by the organizer.".formatted(event.eventTitle()),
                NotificationType.INVITATION_REVOKED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    private void notifyInvitee(Long inviteeId, Long eventPublicId, NotificationData data) {
        try {
            notificationManagementService.create(Set.of(inviteeId), data);
        } catch (RuntimeException e) {
            log.warn("Could not create {} notification for event {}", data.type(), eventPublicId, e);
        }
    }
}
