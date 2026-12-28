package com.tgle.planner.notification.infrastructure;

import com.tgle.planner.notification.application.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationCleanupScheduler {

    private final NotificationService notificationService;

    @Scheduled(cron = "${application.backend.notification.cleanup-cron}")
    public void cleanupOldNotifications() {
        int deletedCount = notificationService.cleanupOldNotifications();
        if (deletedCount > 0) {
            log.info("Deleted {} old notifications", deletedCount);
        }
    }
}
