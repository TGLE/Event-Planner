package com.tgle.planner.event.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.event.domain.repository.EventRepository;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.mapper.EventPersistenceMapper;
import com.tgle.planner.event.infrastructure.persistence.projections.EventSummary;
import com.tgle.planner.event.infrastructure.persistence.projections.PublicEventSummary;
import com.tgle.planner.event.infrastructure.persistence.specifications.PublicEventSpecifications;
import com.tgle.planner.event.infrastructure.persistence.specifications.OrganizerEventSpecifications;
import com.tgle.planner.event.presentation.search.EventSearchCriteria;
import com.tgle.planner.event.presentation.search.PublicEventSearchCriteria;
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
public class EventRepositoryImpl implements EventRepository {

    private final EventJpaRepository eventJpaRepository;
    private final EventPersistenceMapper mapper;

    @Override
    public Optional<Event> findById(Long id) {
        return eventJpaRepository.findById(id)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<Event> findByPublicId(Long publicId) {
        return eventJpaRepository.findByPublicId(publicId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<Event> findLockedByPublicId(Long publicId) {
        return eventJpaRepository.findLockedByPublicId(publicId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Page<EventSummary> getOrganizerEvents(Long organizerId, EventSearchCriteria criteria, Pageable pageable) {
        Specification<EventEntity> specification = OrganizerEventSpecifications.filter(organizerId, criteria);
        return eventJpaRepository.findBy(specification, query -> query
                .as(EventSummary.class)
                .page(pageable));
    }

    @Override
    public Page<PublicEventSummary> getPublicEvents(PublicEventSearchCriteria criteria, Pageable pageable) {
        Specification<EventEntity> specification = PublicEventSpecifications.filter(criteria);
        return eventJpaRepository.findBy(specification, query -> query
                .as(PublicEventSummary.class)
                .page(pageable));
    }

    @Override
    public Page<PublicEventSummary> getPublicEvents(
            Long organizerId, PublicEventSearchCriteria criteria, Pageable pageable
    ) {
        Specification<EventEntity> specification = PublicEventSpecifications.filter(organizerId, criteria);
        return eventJpaRepository.findBy(specification, query -> query
                .as(PublicEventSummary.class)
                .page(pageable));
    }

    @Override
    public Event save(Event event) {
        if (event.getId() == null) {
            EventEntity entity = mapper.toJpaEntity(event);
            return mapper.toDomainEntity(eventJpaRepository.save(entity));
        }
        EventEntity existingEntity = eventJpaRepository.findById(event.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Event"));
        mapper.updateJpaEntity(event, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<Event> saveAll(List<Event> events) {
        Set<Long> existingIds = new HashSet<>();

        for (Event event : events) {
            if (event.getId() == null) {
                continue;
            }

            if (!existingIds.add(event.getId())) {
                throw new IllegalArgumentException("Duplicate event id found: " + event.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<EventEntity> entities = mapper.toJpaEntityList(events);
            return mapper.toDomainEntityList(eventJpaRepository.saveAll(entities));
        }

        Map<Long, EventEntity> existingEntities = eventJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(EventEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Event", "ids", missingIds);
        }

        List<EventEntity> entities = new ArrayList<>(events.size());
        for (Event event : events) {
            if (event.getId() == null) {
                entities.add(mapper.toJpaEntity(event));
                continue;
            }
            EventEntity existing = existingEntities.get(event.getId());
            mapper.updateJpaEntity(event, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(eventJpaRepository.saveAll(entities));
    }
}
