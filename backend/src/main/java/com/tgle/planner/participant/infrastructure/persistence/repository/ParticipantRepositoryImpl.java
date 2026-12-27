package com.tgle.planner.participant.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.domain.repository.ParticipantRepository;
import com.tgle.planner.participant.infrastructure.persistence.ParticipationSpecifications;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.infrastructure.persistence.mapper.ParticipantPersistenceMapper;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipationSummaryView;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class ParticipantRepositoryImpl implements ParticipantRepository {

    private final ParticipantJpaRepository participantJpaRepository;
    private final ParticipantPersistenceMapper mapper;

    @Override
    public Optional<Participant> findByEventIdAndUserId(Long eventId, Long userId) {
        return participantJpaRepository.findByEventIdAndUserId(eventId, userId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<Participant> findByEventIdAndUserPublicId(Long eventId, Long userPublicId) {
        return participantJpaRepository.findByEventIdAndUserPublicId(eventId, userPublicId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Page<ParticipantSummary> findByEventIdAndStatus(Long eventId, ParticipantStatus status, Pageable pageable) {
        return participantJpaRepository.findByEventIdAndStatus(eventId, status, pageable)
                .map(mapper::toSummary);
    }

    @Override
    public Page<ParticipationSummary> findParticipation(Long userId, Pageable pageable) {
        Specification<ParticipantEntity> specification = ParticipationSpecifications.filter(userId);
        return participantJpaRepository.findBy(specification, query -> query
                .as(ParticipationSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public Set<Long> findEventIdsByUserIdAndStatus(Long userId, ParticipantStatus status, Collection<Long> eventIds) {
        return participantJpaRepository.findEventIdsByUserIdAndStatus(userId, status, eventIds);
    }

    @Override
    public Set<Long> findUserIdsByEventIdAndStatus(Long eventId, ParticipantStatus status, Collection<Long> userIds) {
        return participantJpaRepository.findUserIdsByEventIdAndStatus(eventId, status, userIds);
    }

    @Override
    public Set<Long> findUserIdsByEventIdAndStatus(Long eventId, ParticipantStatus status) {
        return participantJpaRepository.findUserIdsByEventIdAndStatus(eventId, status);
    }

    @Override
    public long countByEventIdAndStatus(Long eventId, ParticipantStatus status) {
        return participantJpaRepository.countByEventIdAndStatus(eventId, status);
    }

    @Override
    public boolean existsByEventIdAndUserIdAndStatus(Long eventId, Long userId, ParticipantStatus status) {
        return participantJpaRepository.existsByEventIdAndUserIdAndStatus(eventId, userId, status);
    }

    @Override
    public void delete(Participant participant) {
        participantJpaRepository.deleteById(participant.getId());
    }

    @Override
    public Participant save(Participant participant) {
        if (participant.getId() == null) {
            ParticipantEntity entity = mapper.toJpaEntity(participant);
            return mapper.toDomainEntity(participantJpaRepository.save(entity));
        }
        ParticipantEntity existingEntity = participantJpaRepository.findById(participant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Participant"));
        mapper.updateJpaEntity(participant, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<Participant> saveAll(List<Participant> participants) {
        Set<Long> existingIds = new HashSet<>();

        for (Participant participant : participants) {
            if (participant.getId() == null) {
                continue;
            }

            if (!existingIds.add(participant.getId())) {
                throw new IllegalArgumentException("Duplicate participant id found: " + participant.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<ParticipantEntity> entities = mapper.toJpaEntityList(participants);
            return mapper.toDomainEntityList(participantJpaRepository.saveAll(entities));
        }

        Map<Long, ParticipantEntity> existingEntities = participantJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(ParticipantEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Participant", "ids", missingIds);
        }

        List<ParticipantEntity> entities = new ArrayList<>(participants.size());
        for (Participant participant : participants) {
            if (participant.getId() == null) {
                entities.add(mapper.toJpaEntity(participant));
                continue;
            }
            ParticipantEntity existing = existingEntities.get(participant.getId());
            mapper.updateJpaEntity(participant, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(participantJpaRepository.saveAll(entities));
    }
}
