package com.tgle.planner.notification.application.event;

import com.tgle.planner.notification.domain.Notification;

import java.util.List;

public record NotificationCreatedEvent(
        List<Notification> notifications
) {
}
