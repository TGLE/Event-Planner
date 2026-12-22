package com.tgle.planner.event.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseEventControllerTest extends BaseControllerTest {

    protected static final String EVENT_PATH = ApiPaths.EVENTS;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    @Autowired
    protected ParticipantJpaRepository participantJpaRepository;

    protected EventEntity event;
    protected UserEntity organizer;
    protected UserEntity user;

    @BeforeEach
    protected void setUp() {
        organizer = signIn(1L, "John", "Doe");
    }

    protected String eventPath(Long publicId) {
        return EVENT_PATH + "/" + publicId;
    }
}
