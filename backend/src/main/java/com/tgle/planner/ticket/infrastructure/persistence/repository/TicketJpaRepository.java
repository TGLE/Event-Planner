package com.tgle.planner.ticket.infrastructure.persistence.repository;

import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.projections.TicketSoldCountView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketJpaRepository extends JpaRepository<TicketEntity, Long> {
    Optional<TicketEntity> findByEventIdAndUserIdAndStatus(Long eventId, Long userId, TicketStatus status);
    Optional<TicketEntity> findByEventIdAndUserId(Long eventId, Long userId);
    Optional<TicketEntity> findByEventIdAndCheckInToken(Long eventId, String checkInToken);

    @Query("""
        SELECT t.ticketType.id, COUNT(t)
        FROM TicketEntity t
        WHERE t.event.id = :eventId AND t.status = :status AND t.ticketType IS NOT NULL
        GROUP BY t.ticketType.id
        """)
    List<TicketSoldCountView> countTicketsByType(
            @Param("eventId") Long eventId,
            @Param("status") TicketStatus status
    );

    long countByTicketTypeId(Long ticketTypeId);
    long countByTicketTypeIdAndStatus(Long ticketTypeId, TicketStatus status);
    boolean existsByEventIdAndPaymentReferenceIsNotNull(Long eventId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM TicketEntity t WHERE t.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
}
