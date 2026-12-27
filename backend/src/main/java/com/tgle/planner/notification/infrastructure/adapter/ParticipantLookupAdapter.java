package com.tgle.planner.notification.infrastructure.adapter;

import com.tgle.planner.notification.application.port.EventParticipantLookup;
import com.tgle.planner.participant.application.service.ParticipantLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class ParticipantLookupAdapter implements EventParticipantLookup {

    private final ParticipantLookupService participantLookupService;

    @Override
    public Set<Long> findJoinedUserIds(Long eventId) {
        return participantLookupService.findJoinedUserIds(eventId);
    }
}
