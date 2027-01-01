package com.tgle.planner.invitation.infrastructure.persistence.repository;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface InvitationJpaRepository extends JpaRepository<InvitationEntity, Long>,
        JpaSpecificationExecutor<InvitationEntity> {
    Optional<InvitationEntity> findByEventIdAndInviteeId(Long eventId, Long inviteeId);
    Optional<InvitationEntity> findByEventIdAndInviteePublicId(Long eventId, Long inviteePublicId);
    List<InvitationEntity> findAllByEventId(Long eventId);
    List<InvitationEntity> findByEventIdAndInviteeIdIn(Long eventId, Collection<Long> inviteeIds);

    @Query("""
        SELECT i.invitee.id FROM InvitationEntity i
        WHERE i.event.id = :eventId AND i.status = :status AND i.expiresAt > :now
        """)
    Set<Long> findInviteeIdsByEventIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("status") InvitationStatus status,
            @Param("now") Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        DELETE FROM InvitationEntity i
        WHERE (i.status = :pendingStatus AND i.expiresAt <= :now)
        OR (i.status = :declinedStatus AND i.respondedAt <= :now)
        """)
    int deleteOldInvitations(
            @Param("pendingStatus") InvitationStatus pendingStatus,
            @Param("declinedStatus") InvitationStatus declinedStatus,
            @Param("now") Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM InvitationEntity i WHERE i.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
}
