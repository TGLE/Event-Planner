package com.tgle.planner.event;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.exception.InvalidEventException;
import com.tgle.planner.event.domain.data.EventCreateData;
import com.tgle.planner.event.domain.data.EventUpdateData;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.shared.domain.Capacity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.openapitools.jackson.nullable.JsonNullable;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class EventUpdateTest {

    private final TestClock testClock = new TestClock();
    private static final Duration LEAD = Duration.ofHours(2);
    private static final Instant START_TIME = TestClock.DEFAULT_NOW.plus(Duration.ofHours(3));
    private static final Instant END_TIME = START_TIME.plus(Duration.ofHours(2));
    private static final Instant CHECK_IN_OPEN = START_TIME.minus(LEAD);

    @Nested
    class PublishedEventTimeUpdateTests {

        private Event event;

        @BeforeEach
        void setUpPublishedEvent() {
            event = publishedEvent();
        }

        @Nested
        class PublishedStartTimeUpdateTests {

            @Test
            void shouldSucceedOneSecondBeforeCheckInOpens() {
                testClock.setTime(CHECK_IN_OPEN.minusSeconds(1));

                assertUpdateSucceeded(event, updateWithStartTime(START_TIME.plus(Duration.ofHours(1))), testClock.instant());
            }

            @Test
            void shouldFailAtExactMomentCheckInOpens() {
                testClock.setTime(CHECK_IN_OPEN);

                assertUpdateFailed(event, updateWithStartTime(START_TIME.plus(Duration.ofHours(1))), testClock.instant());
            }

            @Test
            void shouldFailAfterCheckInOpens() {
                testClock.setTime(CHECK_IN_OPEN.plusSeconds(1));

                assertUpdateFailed(event, updateWithStartTime(START_TIME.plus(Duration.ofHours(1))), testClock.instant());
            }

            @Test
            void shouldFailWhenNewStartTimeIsAtOrBeforeNow() {
                testClock.setTime(CHECK_IN_OPEN.minus(Duration.ofHours(1)));
                Instant now = testClock.instant();

                assertUpdateFailed(event, updateWithStartTime(now), now);

                assertUpdateFailed(event, updateWithStartTime(now.minusSeconds(1)), now);
            }

            @Test
            void shouldFailWhenClearingStartTime() {
                testClock.setTime(CHECK_IN_OPEN.minus(Duration.ofHours(1)));

                assertUpdateFailed(event, updateWithStartTime(null), testClock.instant());
            }

            @Test
            void shouldSucceedNoOpStartTimeInsideCheckInWindow() {
                testClock.setTime(CHECK_IN_OPEN.plus(Duration.ofMinutes(30)));

                assertUpdateSucceeded(event, updateWithStartTime(START_TIME), testClock.instant());
            }
        }

        @Nested
        class PublishedEndTimeUpdateTests {

            @Test
            void shouldSucceedDuringCheckInWindowAndWhileInProgress() {
                EventUpdateData data = updateWithEndTime(END_TIME.plus(Duration.ofHours(1)));

                assertUpdateSucceeded(event, data, CHECK_IN_OPEN.plus(Duration.ofMinutes(10)));
                assertUpdateSucceeded(event, data, START_TIME.plus(Duration.ofHours(1)));
                assertUpdateSucceeded(event, data, END_TIME.minusSeconds(1));
            }

            @Test
            void shouldFailAtExactEndTimeAndAfter() {
                EventUpdateData data = updateWithEndTime(END_TIME.plus(Duration.ofHours(1)));

                assertUpdateFailed(event, data, END_TIME);
                assertUpdateFailed(event, data, END_TIME.plusSeconds(1));
            }

            @Test
            void shouldSucceedWhenNewEndTimeIsAfterStartTimeAndNow() {
                testClock.setTime(START_TIME.plus(Duration.ofHours(1)));
                Instant now = testClock.instant();

                assertUpdateSucceeded(event, updateWithEndTime(now.plus(Duration.ofMinutes(15))), now);
            }

            @Test
            void shouldFailWhenEndTimeIsAtOrBeforeNow() {
                testClock.setTime(START_TIME.plus(Duration.ofHours(1)));
                Instant now = testClock.instant();

                assertUpdateFailed(event, updateWithEndTime(now), now);
                assertUpdateFailed(event, updateWithEndTime(now.minusSeconds(1)), now);
            }

            @Test
            void shouldFailWhenClearingEndTime() {
                assertUpdateFailed(event, updateWithEndTime(null), testClock.instant());
            }
        }

        @Nested
        class TimeRangeUpdateTests {

            @Test
            void shouldSucceedWhenBothStartTimeAndEndTimeAreSynchronized() {
                testClock.setTime(CHECK_IN_OPEN.minusSeconds(1));
                EventUpdateData data = updateWithTimes(END_TIME.plus(Duration.ofHours(1)),
                        END_TIME.plus(Duration.ofHours(4)));

                assertUpdateSucceeded(event, data, testClock.instant());
            }

            @Test
            void shouldFailWhenStartTimeIsAtOrAfterExistingEndTime() {
                Instant now = testClock.instant();

                EventUpdateData atEndData = updateWithStartTime(END_TIME);
                assertThatThrownBy(() -> {
                    event.ensureCanUpdate(atEndData, now, LEAD);
                    event.update(atEndData);
                }).isInstanceOf(InvalidEventException.class);

                EventUpdateData afterEndData = updateWithStartTime(END_TIME.plus(Duration.ofMinutes(10)));
                assertThatThrownBy(() -> {
                    event.ensureCanUpdate(afterEndData, now, LEAD);
                    event.update(afterEndData);
                }).isInstanceOf(InvalidEventException.class);
            }

            @Test
            void shouldFailWhenEndTimeIsAtOrBeforeExistingStartTime() {
                Instant now = testClock.instant();

                EventUpdateData atStartData = updateWithEndTime(START_TIME);
                assertThatThrownBy(() -> {
                    event.ensureCanUpdate(atStartData, now, LEAD);
                    event.update(atStartData);
                }).isInstanceOf(InvalidEventException.class);

                EventUpdateData beforeStartData = updateWithEndTime(START_TIME.minus(Duration.ofMinutes(10)));
                assertThatThrownBy(() -> {
                    event.ensureCanUpdate(beforeStartData, now, LEAD);
                    event.update(beforeStartData);
                }).isInstanceOf(InvalidEventException.class);
            }
        }
    }

    private void assertUpdateSucceeded(Event event, EventUpdateData data, Instant now) {
        assertThatCode(() -> event.ensureCanUpdate(data, now, LEAD))
                .doesNotThrowAnyException();
    }

    private void assertUpdateFailed(Event event, EventUpdateData data, Instant now) {
        assertThatThrownBy(() -> event.ensureCanUpdate(data, now, LEAD))
                .isInstanceOf(InvalidEventException.class);
    }

    private EventUpdateData updateWithStartTime(Instant startTime) {
        return updateTimes(JsonNullable.of(startTime), JsonNullable.undefined());
    }

    private EventUpdateData updateWithEndTime(Instant endTime) {
        return updateTimes(JsonNullable.undefined(), JsonNullable.of(endTime));
    }

    private EventUpdateData updateWithTimes(Instant startTime, Instant endTime) {
        return updateTimes(JsonNullable.of(startTime), JsonNullable.of(endTime));
    }

    private EventUpdateData updateTimes(JsonNullable<Instant> startTime, JsonNullable<Instant> endTime) {
        return new EventUpdateData(
                null,
                JsonNullable.undefined(),
                JsonNullable.undefined(),
                startTime,
                endTime,
                JsonNullable.undefined(),
                JsonNullable.undefined(),
                JsonNullable.undefined()
        );
    }

    private Event publishedEvent() {
        EventCreateData createData = new EventCreateData(
                "Test Event",
                "Test location",
                "Event description",
                START_TIME,
                END_TIME,
                Capacity.unlimited(),
                EventVisibility.PRIVATE,
                EventEntryType.FREE
        );
        return Event.create(createData, 1L, 1L).publish(testClock.instant());
    }
}
