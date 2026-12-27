package com.tgle.planner.ticket.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.ticket.domain.criteria.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.domain.repository.TicketTypeRepository;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.mapper.TicketTypePersistenceMapper;
import com.tgle.planner.ticket.infrastructure.persistence.specifications.TicketTypeSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class TicketTypeRepositoryImpl implements TicketTypeRepository {

    private final TicketTypeJpaRepository ticketTypeJpaRepository;
    private final TicketTypePersistenceMapper mapper;

    @Override
    public Optional<TicketType> findById(Long id) {
        return ticketTypeJpaRepository.findById(id)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<TicketType> findByPublicIdAndEventId(Long publicId, Long eventId) {
        return ticketTypeJpaRepository.findByPublicIdAndEventId(publicId, eventId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public List<TicketType> findAll(Long eventId, TicketTypeSearchCriteria criteria) {
        Specification<TicketTypeEntity> specification = TicketTypeSpecifications.filter(eventId, criteria);
        Sort sort = Sort.by(Sort.Direction.ASC, "id");
        return mapper.toDomainEntityList(ticketTypeJpaRepository.findAll(specification, sort));
    }

    @Override
    public void delete(TicketType ticketType) {
        ticketTypeJpaRepository.deleteById(ticketType.getId());
    }

    @Override
    public boolean existsByEventIdAndNameIgnoreCase(Long eventId, String name) {
        return ticketTypeJpaRepository.existsByEventIdAndNameIgnoreCase(eventId, name);
    }

    @Override
    public boolean existsByEventIdAndNameIgnoreCaseAndIdNot(Long eventId, String name, Long ticketTypeId) {
        return ticketTypeJpaRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(eventId, name, ticketTypeId);
    }

    @Override
    public TicketType save(TicketType ticketType) {
        if (ticketType.getId() == null) {
            TicketTypeEntity entity = mapper.toJpaEntity(ticketType);
            return mapper.toDomainEntity(ticketTypeJpaRepository.save(entity));
        }
        TicketTypeEntity existingEntity = ticketTypeJpaRepository.findById(ticketType.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type"));
        mapper.updateJpaEntity(ticketType, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<TicketType> saveAll(List<TicketType> ticketTypes) {
        Set<Long> existingIds = new HashSet<>();

        for (TicketType ticketType : ticketTypes) {
            if (ticketType.getId() == null) {
                continue;
            }

            if (!existingIds.add(ticketType.getId())) {
                throw new IllegalArgumentException("Duplicate ticket type id found: " + ticketType.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<TicketTypeEntity> entities = mapper.toJpaEntityList(ticketTypes);
            return mapper.toDomainEntityList(ticketTypeJpaRepository.saveAll(entities));
        }

        Map<Long, TicketTypeEntity> existingEntities = ticketTypeJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(TicketTypeEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Ticket type", "ids", missingIds);
        }

        List<TicketTypeEntity> entities = new ArrayList<>(ticketTypes.size());
        for (TicketType ticketType : ticketTypes) {
            if (ticketType.getId() == null) {
                entities.add(mapper.toJpaEntity(ticketType));
                continue;
            }
            TicketTypeEntity existing = existingEntities.get(ticketType.getId());
            mapper.updateJpaEntity(ticketType, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(ticketTypeJpaRepository.saveAll(entities));
    }
}
