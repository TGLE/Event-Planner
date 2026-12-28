package com.tgle.planner.event;

import com.tgle.planner.BaseIntegrationTest;
import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.EventCompletionScheduler;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class EventCompletionSchedulerTest extends BaseIntegrationTest {

    @Autowired
    private EventCompletionScheduler eventCompletionScheduler;

    @Autowired
    private EventJpaRepository eventJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    private EventEntity event;
    private UserEntity organizer;
    private final Instant now = TestClock.DEFAULT_NOW;

    @BeforeEach
    void setUp() {
        organizer = userJpaRepository.save(UserTestFactory.createPrivateUser(1L, "John", "Doe"));
    }

    @Test
    void shouldSucceedFinishingActiveEventsWithPassedEndTimeAndExactEndTime() {
        EventEntity passedEndTime = saveExpiredEvent(EventTestFactory.publishedPublicBuilder(1L, organizer));
        EventEntity exactEndTime = saveEventWithEndTime(EventTestFactory.publishedPublicBuilder(2L, organizer), now);

        eventCompletionScheduler.finishExpiredEvents();

        assertThat(eventJpaRepository.findAllById(Set.of(passedEndTime.getId(), exactEndTime.getId())))
                .hasSize(2)
                .allSatisfy(saved -> {
                    assertThat(saved.getStatus()).isEqualTo(EventStatus.FINISHED);
                    assertThat(saved.getState()).isEqualTo(EventState.ACTIVE);
                    assertThat(saved.getDates().getFinishedAt()).isEqualTo(now);
                });
    }

    @Test
    void shouldSucceedNotFinishingActiveEventWhenEndTimeIsInTheFuture() {
        event = saveEventWithEndTime(EventTestFactory.publishedPublicBuilder(1L, organizer), now.plusSeconds(1));

        eventCompletionScheduler.finishExpiredEvents();

        assertThat(eventJpaRepository.findById(event.getId()))
                .hasValueSatisfying(saved -> {
                    assertThat(saved.getStatus()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(saved.getDates().getFinishedAt()).isNull();
                });
    }

    @Nested
    class EventIsInvalidStateTests {

        @Test
        void shouldNotFinishDraftEvent() {
            event = saveExpiredEvent(EventTestFactory.defaultBuilder(1L, organizer));

            eventCompletionScheduler.finishExpiredEvents();

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(saved -> {
                        assertThat(saved.getStatus()).isEqualTo(EventStatus.DRAFT);
                        assertThat(saved.getDates()).isNull();
                    });
        }

        @Test
        void shouldNotFinishCancelledEvent() {
            event = saveExpiredEvent(EventTestFactory.cancelledPublicBuilder(1L, organizer));

            eventCompletionScheduler.finishExpiredEvents();

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(saved -> {
                        assertThat(saved.getStatus()).isEqualTo(EventStatus.CANCELLED);
                        assertThat(saved.getDates().getFinishedAt()).isNull();
                    });
        }

        @Test
        void shouldNotFinishDeletedEvent() {
            event = saveExpiredEvent(EventTestFactory.deletedPublishedPublicBuilder(1L, organizer));

            eventCompletionScheduler.finishExpiredEvents();

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(saved -> {
                        assertThat(saved.getState()).isEqualTo(EventState.DELETED);
                        assertThat(saved.getDates().getFinishedAt()).isNull();
                    });
        }

        @Test
        void shouldNotFinishAlreadyFinishedEvent() {
            event = saveExpiredEvent(EventTestFactory.finishedPublicBuilder(1L, organizer));

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(saved -> {
                        assertThat(saved.getStatus()).isEqualTo(EventStatus.FINISHED);
                        assertThat(saved.getDates().getFinishedAt()).isEqualTo(event.getDates().getFinishedAt());
                    });
        }
    }

    private EventEntity saveExpiredEvent(EventEntity.EventEntityBuilder event) {
        return saveEventWithEndTime(event, now.minusSeconds(1));
    }

    private EventEntity saveEventWithEndTime(EventEntity.EventEntityBuilder event, Instant endTime) {
        return eventJpaRepository.save(event
                .startTime(now.minus(Duration.ofHours(1)))
                .endTime(endTime).build());
    }
}
