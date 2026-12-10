package com.tgle.planner.participant.application.service;

import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.domain.repository.ParticipantRepository;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ParticipantLookupService {

    private final ParticipantRepository participantRepository;

    @Transactional(readOnly = true)
    public Optional<Participant> findByEventIdAndUserId(Long eventId, Long userId) {
        return participantRepository.findByEventIdAndUserId(eventId, userId);
    }

    @Transactional(readOnly = true)
    public Optional<Participant> findByEventIdAndUserPublicId(Long eventId, Long userPublicId) {
        return participantRepository.findByEventIdAndUserPublicId(eventId, userPublicId);
    }

    @Transactional(readOnly = true)
    public Page<ParticipantSummary> findJoinedSummaries(Long eventId, Pageable pageable) {
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by("id")));
        return participantRepository.findByEventIdAndStatus(eventId, ParticipantStatus.JOINED, sortedPageable);
    }

    @Transactional(readOnly = true)
    public Set<Long> findJoinedEventIds(Long userId, Collection<Long> eventIds) {
        if (eventIds.isEmpty()) {
            return Set.of();
        }
        return participantRepository.findEventIdsByUserIdAndStatus(userId, ParticipantStatus.JOINED, eventIds);
    }

    @Transactional(readOnly = true)
    public Set<Long> findJoinedUserIds(Long eventId, Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return Set.of();
        }
        return participantRepository.findUserIdsByEventIdAndStatus(eventId, ParticipantStatus.JOINED, userIds);
    }

    @Transactional(readOnly = true)
    public boolean isJoined(Long eventId, Long userId) {
        return userId != null
                && participantRepository.existsByEventIdAndUserIdAndStatus(eventId, userId, ParticipantStatus.JOINED);
    }

    @Transactional(readOnly = true)
    public long countJoined(Long eventId) {
        return participantRepository.countByEventIdAndStatus(eventId, ParticipantStatus.JOINED);
    }
}
