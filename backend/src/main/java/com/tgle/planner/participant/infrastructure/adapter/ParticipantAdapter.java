package com.tgle.planner.participant.infrastructure.adapter;

import com.tgle.planner.event.application.port.ParticipantChecker;
import com.tgle.planner.event.application.port.ParticipantCounter;
import com.tgle.planner.participant.application.service.ParticipantLookupService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ParticipantAdapter implements ParticipantCounter, ParticipantChecker {

    private final ParticipantLookupService participantLookupService;

    @Override
    public boolean isJoined(Long eventId, @Nullable Long userId) {
        return participantLookupService.isJoined(eventId, userId);
    }

    @Override
    public long countJoined(Long eventId) {
        return participantLookupService.countJoined(eventId);
    }

    @Override
    public Set<Long> findJoinedEventIds(@Nullable Long userId, Collection<Long> eventIds) {
        return participantLookupService.findJoinedEventIds(userId, eventIds);
    }
}
