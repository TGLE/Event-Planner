package com.tgle.planner.invitation.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.domain.criteria.InvitationFilter;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.invitation.domain.repository.InvitationRepository;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.invitation.infrastructure.persistence.mapper.InvitationPersistenceMapper;
import com.tgle.planner.invitation.infrastructure.persistence.projections.ReceivedInvitationSummaryView;
import com.tgle.planner.invitation.infrastructure.persistence.projections.SentInvitationSummaryView;
import com.tgle.planner.invitation.infrastructure.persistence.specifications.ReceivedInvitationSpecifications;
import com.tgle.planner.invitation.infrastructure.persistence.specifications.SentInvitationSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class InvitationRepositoryImpl implements InvitationRepository {

    private final InvitationJpaRepository invitationJpaRepository;
    private final InvitationPersistenceMapper mapper;

    @Override
    public Optional<Invitation> findByEventIdAndInviteeId(Long eventId, Long inviteeId) {
        return invitationJpaRepository.findByEventIdAndInviteeId(eventId, inviteeId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<Invitation> findByEventIdAndInviteePublicId(Long eventId, Long inviteePublicId) {
        return invitationJpaRepository.findByEventIdAndInviteePublicId(eventId, inviteePublicId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public List<Invitation> findByEventIdAndInviteeIds(Long eventId, Collection<Long> inviteeIds) {
        return mapper.toDomainEntityList(invitationJpaRepository.findByEventIdAndInviteeIdIn(eventId, inviteeIds));
    }

    @Override
    public Set<Long> findInviteeIdsByEventIdAndStatus(Long eventId, InvitationStatus status, Instant now) {
        return invitationJpaRepository.findInviteeIdsByEventIdAndStatus(eventId, status, now);
    }

    @Override
    public Page<ReceivedInvitationSummary> findReceivedInvitations(
            Long inviteeId, InvitationFilter filter, Instant now, Pageable pageable
    ) {
        Specification<InvitationEntity> specification = ReceivedInvitationSpecifications.filter(inviteeId, filter, now);
        return invitationJpaRepository.findBy(specification, query -> query
                .as(ReceivedInvitationSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public Page<SentInvitationSummary> findSentInvitations(
            Long eventId, InvitationFilter filter, Instant now, Pageable pageable
    ) {
        Specification<InvitationEntity> specification = SentInvitationSpecifications.filter(eventId, filter, now);
        return invitationJpaRepository.findBy(specification, query -> query
                .as(SentInvitationSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public void delete(Invitation invitation) {
        invitationJpaRepository.deleteById(invitation.getId());
    }

    @Override
    public int deleteOldInvitations(InvitationStatus pendingStatus, InvitationStatus declinedStatus, Instant now) {
        return invitationJpaRepository.deleteOldInvitations(pendingStatus, declinedStatus, now);
    }

    @Override
    public Invitation save(Invitation invitation) {
        if (invitation.getId() == null) {
            InvitationEntity entity = mapper.toJpaEntity(invitation);
            return mapper.toDomainEntity(invitationJpaRepository.save(entity));
        }
        InvitationEntity existingEntity = invitationJpaRepository.findById(invitation.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invitation"));
        mapper.updateJpaEntity(invitation, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<Invitation> saveAll(List<Invitation> invitations) {
        Set<Long> existingIds = new HashSet<>();

        for (Invitation invitation : invitations) {
            if (invitation.getId() == null) {
                continue;
            }

            if (!existingIds.add(invitation.getId())) {
                throw new IllegalArgumentException("Duplicate invitation id found: " + invitation.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<InvitationEntity> entities = mapper.toJpaEntityList(invitations);
            return mapper.toDomainEntityList(invitationJpaRepository.saveAll(entities));
        }

        Map<Long, InvitationEntity> existingEntities = invitationJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(InvitationEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Invitation", "ids", missingIds);
        }

        List<InvitationEntity> entities = new ArrayList<>(invitations.size());
        for (Invitation invitation : invitations) {
            if (invitation.getId() == null) {
                entities.add(mapper.toJpaEntity(invitation));
                continue;
            }
            InvitationEntity existing = existingEntities.get(invitation.getId());
            mapper.updateJpaEntity(invitation, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(invitationJpaRepository.saveAll(entities));
    }
}
