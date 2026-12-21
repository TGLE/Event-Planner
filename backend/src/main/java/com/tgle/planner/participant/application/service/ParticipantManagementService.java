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

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ParticipantManagementService {

    private final ParticipantRepository participantRepository;

    @Transactional
    public Participant joinEvent(
            Event event, Long userId, EventRole role, @Nullable Participant participant, long joinedCount, Instant now
    ) {
        event.ensureViewableBy(role);
        if (participant != null) {
            participant.ensureEligibleToJoin();
        }
        event.ensureCanBeJoinedBy(userId, joinedCount, now);
        return participantRepository.save(Participant.create(event.getId(), userId));
    }

    @Transactional
    public void leaveEvent(Event event, EventRole role, @Nullable Participant participant) {
        event.ensureViewableBy(role);
        if (participant == null || !participant.isJoined()) {
            throw new ResourceNotFoundException("Participant");
        }
        participantRepository.delete(participant);
    }

    @Transactional
    public Participant removeParticipant(Event event, EventRole role, @Nullable Participant participant) {
        event.ensureModifiableBy(role);
        event.ensureNotDeleted();
        if (participant == null || !participant.isJoined()) {
            throw new ResourceNotFoundException("Participant");
        }
        return participantRepository.save(participant.remove());
    }

    @Transactional
    public void admit(Event event, Long userId, @Nullable Participant participant, long joinedCount, Instant now) {
        if (participant != null) {
            participant.ensureNotJoined();
        }
        event.ensureCanBeJoinedBy(userId, joinedCount, now);
        Participant newParticipant = participant == null
                ? Participant.create(event.getId(), userId)
                : participant.rejoin();
        participantRepository.save(newParticipant);
    }
}
