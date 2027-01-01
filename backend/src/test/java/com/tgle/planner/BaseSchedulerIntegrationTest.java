package com.tgle.planner;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import com.tgle.planner.notification.infrastructure.persistence.repository.NotificationJpaRepository;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

public class BaseSchedulerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    protected UserJpaRepository userJpaRepository;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    @Autowired
    protected InvitationJpaRepository invitationJpaRepository;

    @Autowired
    protected NotificationJpaRepository notificationJpaRepository;

    protected final Instant now = TestClock.DEFAULT_NOW;
    protected UserEntity organizer;
}
