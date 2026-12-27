package com.tgle.planner.notification.factory;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

public final class NotificationTestFactory {

    private NotificationTestFactory() {}

    public static Notification createDomain(Long publicId, Long recipientId) {
        return Notification.builder()
                .publicId(publicId)
                .recipientId(recipientId)
                .title("Test Notification")
                .message("Test message")
                .type(NotificationType.EVENT_CANCELLED)
                .resourceType(NotificationResourceType.EVENT)
                .resourcePublicId(1L)
                .readAt(null)
                .sentAt(TestClock.DEFAULT_NOW)
                .build();
    }

    public static NotificationEntity createRead(Long publicId, UserEntity recipient) {
        return defaultBuilder(publicId, recipient)
                .readAt(TestClock.DEFAULT_NOW).build();
    }

    public static NotificationEntity createUndread(Long publicId, UserEntity recipient) {
        return defaultBuilder(publicId, recipient).build();
    }

    public static NotificationEntity.NotificationEntityBuilder defaultBuilder(Long publicId, UserEntity recipient) {
        return NotificationEntity.builder()
                .publicId(publicId)
                .recipient(recipient)
                .title("Test Notification")
                .message("Test message")
                .type(NotificationType.EVENT_CANCELLED)
                .resourceType(NotificationResourceType.EVENT)
                .resourcePublicId(1L)
                .readAt(null);
    }
}
