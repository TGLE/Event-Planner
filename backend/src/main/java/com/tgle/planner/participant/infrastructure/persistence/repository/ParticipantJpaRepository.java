package com.tgle.planner.participant.infrastructure.persistence.repository;

import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipantSummaryView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface ParticipantJpaRepository extends JpaRepository<ParticipantEntity, Long>,
        JpaSpecificationExecutor<ParticipantEntity> {
    Optional<ParticipantEntity> findByEventIdAndUserId(Long eventId, Long userId);

    @EntityGraph(attributePaths = "user")
    Optional<ParticipantEntity> findByEventIdAndUserPublicId(Long eventId, Long userPublicId);

    Page<ParticipantSummaryView> findByEventIdAndStatus(Long eventId, ParticipantStatus status, Pageable pageable);

    @Query("""
        SELECT p.event.id FROM ParticipantEntity p
        WHERE p.user.id = :userId AND p.status = :status AND p.event.id IN :eventIds
        """)
    Set<Long> findEventIdsByUserIdAndStatus(
            @Param("userId") Long userId,
            @Param("status") ParticipantStatus status,
            @Param("eventIds") Collection<Long> eventIds
    );

    @Query("""
        SELECT p.user.id FROM ParticipantEntity p
        WHERE p.event.id = :eventId and p.status = :status AND p.user.id IN :userIds
        """)
    Set<Long> findUserIdsByEventIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("status") ParticipantStatus status,
            @Param("userIds") Collection<Long> userIds
    );

    @Query("""
        SELECT p.user.id FROM ParticipantEntity p
        WHERE p.event.id = :eventId AND p.status = :status
        """)
    Set<Long> findUserIdsByEventIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("status") ParticipantStatus status
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ParticipantEntity p WHERE p.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);

    long countByEventIdAndStatus(Long eventId, ParticipantStatus status);
    boolean existsByEventIdAndUserIdAndStatus(Long eventId, Long userId, ParticipantStatus status);
}
