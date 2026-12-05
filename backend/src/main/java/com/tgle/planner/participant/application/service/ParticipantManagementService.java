package com.tgle.planner.participant.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.domain.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ParticipantManagementService {

    private final ParticipantRepository participantRepository;

    @Transactional
    public Participant joinEvent(
            Event event, Long userId, EventRole role, @Nullable Participant existing, long joinedCount
    ) {
        event.ensureViewableBy(role);
        if (existing != null) {
            existing.ensureEligibleToJoin();
        }
        event.ensureCanBeJoinedBy(userId, joinedCount);
        return participantRepository.save(Participant.join(event.getId(), userId));
    }

    @Transactional
    public void leaveEvent(Event event, EventRole role, @Nullable Participant existing) {
        event.ensureViewableBy(role);
        if (existing == null || !existing.isJoined()) {
            throw new ResourceNotFoundException("Participant");
        }
        participantRepository.delete(existing);
    }

    @Transactional
    public void removeParticipant(Event event, EventRole role, @Nullable Participant participant) {
        event.ensureModifiableBy(role);
        if (participant == null || !participant.isJoined()) {
            throw new ResourceNotFoundException("Participant");
        }
        participantRepository.save(participant.remove());
    }
}
