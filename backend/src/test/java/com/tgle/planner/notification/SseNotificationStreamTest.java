package com.tgle.planner.notification;

import com.tgle.planner.core.properties.NotificationStreamProperties;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.presentation.NotificationMapper;
import com.tgle.planner.notification.presentation.dto.response.NotificationResponse;
import com.tgle.planner.notification.presentation.sse.SseNotificationStream;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

public class SseNotificationStreamTest {

    private final NotificationStreamProperties properties = new NotificationStreamProperties(Duration.ofMinutes(5), 2);
    private final NotificationMapper mapper = Mappers.getMapper(NotificationMapper.class);
    private final Queue<RecordingSseEmitter> nextEmitters = new ArrayDeque<>();

    private final SseNotificationStream stream = new SseNotificationStream(properties, mapper) {

        @Override
        protected SseEmitter createEmitter() {
            return nextEmitters.isEmpty() ? new RecordingSseEmitter() : nextEmitters.remove();
        }
    };

    @Test
    void shouldSucceedPublishingToAllRecipientConnections() {
        RecordingSseEmitter firstTab = subscribeWithRecorder(1L);
        RecordingSseEmitter secondTab = subscribeWithRecorder(1L);

        Notification notification = NotificationTestFactory.createDomain(1L, 1L);

        stream.publish(notification);

        assertThat(firstTab.sentEvents).hasSize(2);
        assertThat(secondTab.sentEvents).hasSize(2);
        assertThat(firstTab.lastPayload()).isEqualTo(mapper.toResponse(notification));
    }

    @Test
    void shouldSucceedSkippingOtherUsersConnections() {
        RecordingSseEmitter userFirstTab = subscribeWithRecorder(1L);
        RecordingSseEmitter userSecondTab = subscribeWithRecorder(2L);

        stream.publish(NotificationTestFactory.createDomain(1L, 1L));

        assertThat(userFirstTab.sentEvents).hasSize(2);
        assertThat(userSecondTab.sentEvents).hasSize(1);
    }

    @Test
    void shouldSucceedEvictingOldestConnectionOverLimit() {
        RecordingSseEmitter firstTab = subscribeWithRecorder(1L);
        RecordingSseEmitter secondTab = subscribeWithRecorder(1L);
        RecordingSseEmitter thirdTab = subscribeWithRecorder(1L);

        assertThat(firstTab.completed).isTrue();
        assertThat(secondTab.completed).isFalse();
        assertThat(thirdTab.completed).isFalse();

        stream.publish(NotificationTestFactory.createDomain(1L, 1L));

        assertThat(firstTab.sentEvents).hasSize(1);
        assertThat(secondTab.sentEvents).hasSize(2);
        assertThat(thirdTab.sentEvents).hasSize(2);
    }

    @Test
    void shouldSucceedRemovingClosedOrFailedConnections() {
        RecordingSseEmitter completedTab = subscribeWithRecorder(1L);
        completedTab.complete();

        RecordingSseEmitter failingTab = subscribeWithRecorder(1L);
        failingTab.failOnNextSend = true;

        stream.publish(NotificationTestFactory.createDomain(1L, 1L));
        assertThat(failingTab.sentEvents).hasSize(1);

        failingTab.failOnNextSend = false;
        stream.publish(NotificationTestFactory.createDomain(2L, 1L));
        assertThat(completedTab.sentEvents).hasSize(1);
        assertThat(failingTab.sentEvents).hasSize(1);
    }

    @Test
    void shouldSucceedHeartbeatWhenEmpty() {
        assertThatCode(stream::heartbeat).doesNotThrowAnyException();
    }

    private RecordingSseEmitter subscribeWithRecorder(Long userId) {
        RecordingSseEmitter recorder = new RecordingSseEmitter();
        nextEmitters.add(recorder);
        stream.subscribe(userId, List::of);
        return recorder;
    }

    private static final class RecordingSseEmitter extends SseEmitter {
        private final List<Set<DataWithMediaType>> sentEvents = new ArrayList<>();
        private boolean completed = false;
        private boolean failOnNextSend = false;
        private Runnable completionCallBack;

        RecordingSseEmitter() {
            super(60000L);
        }

        @Override
        public void send(@NonNull SseEventBuilder builder) throws IOException {
            if (failOnNextSend) {
                throw new IOException("Broken pipe");
            }
            sentEvents.add(builder.build());
        }

        @Override
        public synchronized void complete() {
            completed = true;
            if (completionCallBack != null) {
                completionCallBack.run();
            }
        }

        @Override
        public synchronized void onCompletion(@NonNull Runnable callback) {
            this.completionCallBack = callback;
        }

        Object lastPayload() {
            return sentEvents.getLast().stream()
                    .map(DataWithMediaType::getData)
                    .filter(NotificationResponse.class::isInstance)
                    .findFirst()
                    .orElseThrow();
        }
    }
}
