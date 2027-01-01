package com.tgle.planner.participant.infrastructure.adapter;

import com.tgle.planner.event.application.port.EventDataPurger;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ParticipantPurgeAdapter implements EventDataPurger {

    private final ParticipantJpaRepository participantJpaRepository;

    @Override
    public void purgeByEventId(Long eventId) {
        participantJpaRepository.deleteByEventId(eventId);
    }
}
