package com.tgle.planner.event.infrastructure.persistence.repository;

import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EventJpaRepository extends JpaRepository<EventEntity, Long>, JpaSpecificationExecutor<EventEntity> {
    Optional<EventEntity> findByPublicId(Long publicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EventEntity> findLockedByPublicId(Long publicId);

    @Query("""
            SELECT e.publicId FROM EventEntity e
            WHERE e.state = :deletedState AND e.dates.deletedAt <= :cutoff
            ORDER BY e.dates.deletedAt ASC
            """)
    List<Long> findPurgeCandidatePublicIds(
            @Param("deletedState") EventState deletedState,
            @Param("cutoff") Instant cutoff,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE EventEntity e
            SET e.status = :finishedStatus, e.dates.finishedAt = :now, e.updatedAt = :now
            WHERE e.status = :publishedStatus AND e.state = :state AND e.endTime <= :now
            """)
    int finishExpiredEvents(
            @Param("finishedStatus") EventStatus finishedStatus,
            @Param("publishedStatus") EventStatus publishedStatus,
            @Param("state") EventState state,
            @Param("now") Instant now
    );
}
