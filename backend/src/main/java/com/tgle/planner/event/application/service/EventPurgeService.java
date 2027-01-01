package com.tgle.planner.event.application.service;

import com.tgle.planner.core.properties.EventProperties;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.event.domain.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventPurgeService {

    private static final int PURGE_BATCH_SIZE = 100;

    private final EventLookupService eventLookupService;
    private final EventManagementService eventManagementService;
    private final EventRepository eventRepository;
    private final EventProperties properties;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public int purgeDeletedEvents() {
        Instant cutoff = Instant.now(clock).minus(properties.deleteRetention());
        List<Long> publicIds = eventRepository.findPurgeCandidatePublicIds(cutoff, PURGE_BATCH_SIZE);
        int purgedCount = 0;

        for (Long publicId : publicIds) {
            if (purgeSingleEvent(publicId, cutoff)) {
                purgedCount++;
            }
        }
        return purgedCount;
    }

    private boolean purgeSingleEvent(Long publicId, Instant cutoff) {
        try {
            return Boolean.TRUE.equals(transactionTemplate.execute(_ -> {
                Event event = eventLookupService.findLockedByPublicId(publicId);
                return eventManagementService.purgeEvent(event, cutoff);
            }));
        } catch (Exception e) {
            log.error("Failed to purge deleted event publicId?{}", publicId, e);
            return false;
        }
    }
}
