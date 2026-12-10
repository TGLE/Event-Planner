package com.tgle.planner.invitation.infrastructure.persistence.repository;

import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvitationJpaRepository extends JpaRepository<InvitationEntity, Long>,
        JpaSpecificationExecutor<InvitationEntity> {
    Optional<InvitationEntity> findByEventIdAndInviteeId(Long eventId, Long inviteeId);
    Optional<InvitationEntity> findByEventIdAndInviteePublicId(Long eventId, Long inviteePublicId);
    List<InvitationEntity> findAllByEventId(Long eventId);
    List<InvitationEntity> findByEventIdAndInviteeIdIn(Long eventId, Collection<Long> inviteeIds);
}
