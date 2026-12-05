package com.tgle.planner.ticket.infrastructure.persistence.repository;

import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketTypeJpaRepository extends JpaRepository<TicketTypeEntity, Long> {
}
