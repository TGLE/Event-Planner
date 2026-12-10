package com.tgle.planner.participant.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class BaseParticipantControllerTest extends BaseControllerTest {

    @Autowired
    protected ParticipantJpaRepository participantJpaRepository;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    protected EventEntity event;
    protected UserEntity user;
    protected UserEntity organizer;

    @BeforeEach
    void setUp() {
        user = signIn(1L, "John", "Doe");
        organizer = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }

    protected void assertParticipantStatus(EventEntity event, UserEntity user, ParticipantStatus status) {
        assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .hasValueSatisfying((participant ->
                        assertThat(participant.getStatus()).isEqualTo(status)));
    }

    protected void assertNoParticipantFor(EventEntity event, UserEntity user) {
        assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .isEmpty();
    }

    protected void assertOnlyParticipant(EventEntity event, UserEntity user, ParticipantStatus status) {
        assertThat(participantJpaRepository.findAll())
                .singleElement()
                .satisfies(participant -> {
                    assertThat(participant.getUser().getId()).isEqualTo(user.getId());
                    assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                    assertThat(participant.getStatus()).isEqualTo(status);
                });
    }

    protected void assertNoParticipantCreated() {
        assertThat(participantJpaRepository.findAll()).isEmpty();
    }

    protected String participantPath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + ApiPaths.PARTICIPANTS;
    }
}
