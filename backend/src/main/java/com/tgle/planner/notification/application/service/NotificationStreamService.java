package com.tgle.planner.notification.application.service;

import com.tgle.planner.notification.application.port.NotificationStream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationStreamService {

    private final NotificationLookupService notificationLookupService;
    private final NotificationStream notificationStream;

    public SseEmitter subscribe(Long userId, @Nullable Long lastEventId) {
        return notificationStream.subscribe(userId, () -> lastEventId == null
                ? List.of()
                : notificationLookupService.getMissed(userId, lastEventId));
    }
}
