package com.tgle.planner.invitation.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.invitation.domain.repository.InvitationRepository;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.invitation.infrastructure.persistence.mapper.InvitationPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class InvitationRepositoryImpl implements InvitationRepository {

    private final InvitationJpaRepository invitationJpaRepository;
    private final InvitationPersistenceMapper mapper;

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
