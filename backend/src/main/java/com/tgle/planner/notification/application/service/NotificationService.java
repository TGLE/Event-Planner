package com.tgle.planner.notification.application.service;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.criteria.NotificationFilterCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationManagementService notificationManagementService;
    private final NotificationLookupService notificationLookupService;
    private final Clock clock;

    @Transactional
    public void markRead(Long publicId, Long userId) {
        Notification notification = notificationLookupService.findByPublicIdAndRecipientId(publicId, userId);
        notificationManagementService.markRead(notification, Instant.now(clock));
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationManagementService.markAllRead(userId, Instant.now(clock));
    }

    @Transactional(readOnly = true)
    public Page<NotificationSummary> getNotifications(
            Long userId, NotificationFilterCriteria criteria, Pageable pageable
    ) {
        return notificationLookupService.getNotifications(userId, criteria, pageable);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationLookupService.countUnread(userId);
    }

    @Transactional
    public int cleanupOldNotifications() {
        return notificationManagementService.cleanupOldNotifications(Instant.now(clock));
    }
}
