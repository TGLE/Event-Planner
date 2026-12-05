package com.tgle.planner.invitation.infrastructure.persistence.repository;

import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationJpaRepository extends JpaRepository<InvitationEntity, Long> {
}
