package com.tgle.planner.ticket.infrastructure.persistence.repository;

import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TicketTypeJpaRepository extends JpaRepository<TicketTypeEntity, Long>,
        JpaSpecificationExecutor<TicketTypeEntity> {

    Optional<TicketTypeEntity> findByPublicIdAndEventId(Long publicId, Long eventId);
    boolean existsByEventId(Long eventId);
    boolean existsByEventIdAndNameIgnoreCase(Long eventId, String name);
    boolean existsByEventIdAndNameIgnoreCaseAndIdNot(Long eventId, String name, Long ticketTypeId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM TicketTypeEntity tt WHERE tt.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
}
