package com.tgle.planner.event.infrastructure.persistence;

import com.tgle.planner.event.application.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventCompletionScheduler {

    private final EventService eventService;

    @Scheduled(
            fixedDelayString = "${application.backend.event.finish-interval:1m}",
            initialDelayString = "${application.backend.event.finish-initial-delay:15s}"
    )
    public void finishExpiredEvents() {
        int finishedCount = eventService.finishExpiredEvents();
        if (finishedCount > 0) {
            log.info("Marked {} expired events as finished!", finishedCount);
        }
    }
}
