package com.tgle.planner.notification.application.service;

import com.tgle.planner.core.properties.NotificationProperties;
import com.tgle.planner.event.domain.SnowflakeIdGenerator;
import com.tgle.planner.notification.application.event.NotificationCreatedEvent;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.NotificationRepository;
import com.tgle.planner.notification.domain.data.NotificationData;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationManagementService {

    private final NotificationRepository notificationRepository;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationProperties properties;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<Notification> create(Collection<Long> recipientIds, NotificationData data) {
        if (recipientIds.isEmpty()) {
            return List.of();
        }
        List<Notification> notifications = new LinkedHashSet<>(recipientIds).stream()
                .map(recipientId -> Notification.create(data, snowflakeIdGenerator.nextId(), recipientId))
                .toList();
        List<Notification> saved = notificationRepository.saveAll(notifications);
        eventPublisher.publishEvent(new NotificationCreatedEvent(saved));
        return saved;
    }

    @Transactional
    public void markRead(Notification notification, Instant now) {
        if (notification.isRead()) {
            return;
        }
        notificationRepository.save(notification.markRead(now));
    }

    @Transactional
    public void markAllRead(Long recipientId, Instant now) {
        notificationRepository.markAllRead(recipientId, now);
    }

    @Transactional
    public int cleanupOldNotifications(Instant now) {
        Instant readNow = now.minus(properties.readRetention());
        Instant unreadNow = now.minus(properties.unreadRetention());
        return notificationRepository.deleteOldNotifications(readNow, unreadNow);
    }
}
