package com.tgle.planner.notification.application.port;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.function.Supplier;

public interface NotificationStream {
    SseEmitter subscribe(Long userId, Supplier<List<NotificationSummary>> missed);
    void publish(Notification notification);
}
