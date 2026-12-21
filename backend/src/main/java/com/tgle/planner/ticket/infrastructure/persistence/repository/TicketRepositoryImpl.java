package com.tgle.planner.ticket.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.repository.TicketRepository;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.mapper.TicketPersistenceMapper;
import com.tgle.planner.ticket.infrastructure.persistence.projections.TicketSoldCountView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class TicketRepositoryImpl implements TicketRepository {

    private final TicketJpaRepository ticketJpaRepository;
    private final TicketPersistenceMapper mapper;

    @Override
    public long countByTicketTypeId(Long ticketTypeId) {
        return ticketJpaRepository.countByTicketTypeId(ticketTypeId);
    }

    @Override
    public long countByTicketTypeIdAndStatus(Long ticketTypeId, TicketStatus status) {
        return ticketJpaRepository.countByTicketTypeIdAndStatus(ticketTypeId, status);
    }

    @Override
    public Optional<Ticket> findByEventIdAndUserIdAndStatus(Long eventId, Long userId, TicketStatus status) {
        return ticketJpaRepository.findByEventIdAndUserIdAndStatus(eventId, userId, status)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<Ticket> findByEventIdAndCheckInToken(Long eventId, String checkInToken) {
        return ticketJpaRepository.findByEventIdAndCheckInToken(eventId, checkInToken)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Map<Long, Long> countTicketsByType(Long eventId, TicketStatus status) {
        return ticketJpaRepository.countTicketsByType(eventId, status).stream()
                .collect(Collectors.toMap(TicketSoldCountView::ticketTypeId, TicketSoldCountView::soldCount));
    }

    @Override
    public Ticket save(Ticket ticket) {
        if (ticket.getId() == null) {
            TicketEntity entity = mapper.toJpaEntity(ticket);
            return mapper.toDomainEntity(ticketJpaRepository.save(entity));
        }
        TicketEntity existingEntity = ticketJpaRepository.findById(ticket.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket"));
        mapper.updateJpaEntity(ticket, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<Ticket> saveAll(List<Ticket> tickets) {
        Set<Long> existingIds = new HashSet<>();

        for (Ticket ticket : tickets) {
            if (ticket.getId() == null) {
                continue;
            }

            if (!existingIds.add(ticket.getId())) {
                throw new IllegalArgumentException("Duplicate ticket id found: " + ticket.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<TicketEntity> entities = mapper.toJpaEntityList(tickets);
            return mapper.toDomainEntityList(ticketJpaRepository.saveAll(entities));
        }

        Map<Long, TicketEntity> existingEntities = ticketJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(TicketEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Ticket", "ids", missingIds);
        }

        List<TicketEntity> entities = new ArrayList<>(tickets.size());
        for (Ticket ticket : tickets) {
            if (ticket.getId() == null) {
                entities.add(mapper.toJpaEntity(ticket));
                continue;
            }
            TicketEntity existing = existingEntities.get(ticket.getId());
            mapper.updateJpaEntity(ticket, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(ticketJpaRepository.saveAll(entities));
    }
}
