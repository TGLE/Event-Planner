package com.tgle.planner.participant.domain.repository;

import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.domain.model.Participant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ParticipantRepository {
    Optional<Participant> findByEventIdAndUserId(Long eventId, Long userId);
    Optional<Participant> findByEventIdAndUserPublicId(Long eventId, Long userPublicId);
    Page<ParticipantSummary> findByEventIdAndStatus(Long eventId, ParticipantStatus status, Pageable pageable);
    Page<ParticipationSummary> findParticipation(Long userId, Pageable pageable);
    Set<Long> findEventIdsByUserIdAndStatus(Long userId, ParticipantStatus status, Collection<Long> eventIds);
    Set<Long> findUserIdsByEventIdAndStatus(Long eventId, ParticipantStatus status, Collection<Long> userIds);
    Set<Long> findUserIdsByEventIdAndStatus(Long eventId, ParticipantStatus status);
    long countByEventIdAndStatus(Long eventId, ParticipantStatus status);
    boolean existsByEventIdAndUserIdAndStatus(Long eventId, Long userId, ParticipantStatus status);
    void delete(Participant participant);
    Participant save(Participant participant);
    List<Participant> saveAll(List<Participant> participants);
}
