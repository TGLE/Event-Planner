package com.tgle.planner.notification.application.listener;

import com.tgle.planner.notification.application.event.NotificationCreatedEvent;
import com.tgle.planner.notification.application.port.NotificationStream;
import com.tgle.planner.notification.domain.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationCreatedListener {

    private final NotificationStream notificationStream;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleNotificationCreated(NotificationCreatedEvent event) {
        for (Notification notification : event.notifications()) {
            try {
                notificationStream.publish(notification);
            } catch (RuntimeException e) {
                log.warn("Could not push notification {}", notification.getPublicId(), e);
            }
        }
    }
}
