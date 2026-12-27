package com.tgle.planner.notification.application.listener;

import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.ticket.application.event.TicketPurchasedEvent;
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
public class TicketNotificationListener {

    private final NotificationManagementService notificationManagementService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleTicketPurchased(TicketPurchasedEvent event) {
        send(event.buyerId(), new NotificationData(
                "Ticket Purchased",
                "Your %s ticket for %s is confirmed.".formatted(event.ticketTypeName(), event.eventTitle()),
                NotificationType.TICKET_PURCHASED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));

        send(event.organizerId(), new NotificationData(
                "New Ticket Purchased",
                "A %s ticket was purchased for %s.".formatted(event.ticketTypeName(), event.eventTitle()),
                NotificationType.TICKET_PURCHASED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    private void send(Long recipientId, NotificationData data) {
        try {
            notificationManagementService.create(Set.of(recipientId), data);
        } catch (RuntimeException e) {
            log.warn("Could not create {} notification for user {}", data.type(), recipientId, e);
        }
    }
}
