package com.tgle.planner.event.infrastructure;

import com.tgle.planner.event.application.service.EventPurgeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPurgeScheduler {

    private final EventPurgeService eventPurgeService;

    @Scheduled(cron = "${application.backend.event.purge-cron}")
    public void purgeDeletedEvents() {
        int purgedCount = eventPurgeService.purgeDeletedEvents();
        if (purgedCount > 0) {
            log.info("Purged {} expired deleted events", purgedCount);
        }
    }
}
