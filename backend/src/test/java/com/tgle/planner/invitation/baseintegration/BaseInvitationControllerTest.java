package com.tgle.planner.invitation.baseintegration;

import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseInvitationControllerTest extends BaseControllerTest {

    @Autowired
    protected InvitationJpaRepository invitationJpaRepository;

    @Autowired
    protected ParticipantJpaRepository participantJpaRepository;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    protected EventEntity event;
    protected UserEntity user;
    protected UserEntity organizer;

}
