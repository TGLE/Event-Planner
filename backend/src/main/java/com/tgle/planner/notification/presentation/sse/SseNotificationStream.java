package com.tgle.planner.notification.presentation.sse;

import com.tgle.planner.core.properties.NotificationStreamProperties;
import com.tgle.planner.notification.application.port.NotificationStream;
import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.presentation.NotificationMapper;
import com.tgle.planner.notification.presentation.dto.response.NotificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

@Slf4j
@Component
@RequiredArgsConstructor
public class SseNotificationStream implements NotificationStream {

    private static final String NOTIFICATION_EVENT = "notification";

    private final Map<Long, Deque<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final Executor heartbeatExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final NotificationStreamProperties properties;
    private final NotificationMapper mapper;

    @Override
    public SseEmitter subscribe(Long userId, Supplier<List<NotificationSummary>> missed) {
        SseEmitter emitter = createEmitter();
        emitter.onCompletion(() -> remove(userId, emitter));

        List<NotificationSummary> initial = missed.get();

        register(userId, emitter);
        try {
            if (send(userId, emitter, SseEmitter.event().comment("connected"))) {
                for (NotificationSummary summary : initial) {
                    if (!send(userId, emitter, notificationEvent(mapper.toResponse(summary)))) {
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            remove(userId, emitter);
            emitter.completeWithError(e);
            throw e;
        }
        return emitter;
    }

    @Override
    public void publish(Notification notification) {
        Long userId = notification.getRecipientId();
        Deque<SseEmitter> userEmitters = emitters.get(userId);
        if (userEmitters == null) {
            return;
        }
        NotificationResponse response = mapper.toResponse(notification);
        userEmitters.forEach(emitter -> send(userId, emitter, notificationEvent(response)));
    }

    @Scheduled(fixedDelayString = "${application.backend.notification.stream.heartbeat-interval:25s}")
    public void heartbeat() {
        emitters.forEach((userId, userEmitters) -> userEmitters.forEach(
                emitter -> heartbeatExecutor.execute(() ->
                        send(userId, emitter, SseEmitter.event().comment("heartbeat")))));
    }

    @EventListener(ContextClosedEvent.class)
    public void closeAll() {
        emitters.values().forEach(deque -> deque.forEach(SseEmitter::complete));
    }

    protected SseEmitter createEmitter() {
        return new SseEmitter(properties.sseTimeout().toMillis());
    }

    private SseEmitter.SseEventBuilder notificationEvent(NotificationResponse response) {
        return SseEmitter.event()
                .id(String.valueOf(response.publicId()))
                .name(NOTIFICATION_EVENT)
                .data(response, MediaType.APPLICATION_JSON);
    }

    private void register(Long userId, SseEmitter emitter) {
        int maxConnections = Math.max(1, properties.maxConnectionPerUser());
        List<SseEmitter> evicted = new ArrayList<>();
        emitters.compute(userId, (_, existing) -> {
            Deque<SseEmitter> deque = existing != null ? existing : new ConcurrentLinkedDeque<>();
            deque.addLast(emitter);
            while (deque.size() > maxConnections) {
                SseEmitter oldest = deque.pollFirst();
                if (oldest != null) {
                    evicted.add(oldest);
                }
            }
            return deque;
        });
        evicted.forEach(SseEmitter::complete);
    }

    private boolean send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
            return true;
        } catch (IOException | IllegalStateException e) {
            log.debug("Dropping SSE connection for user {}: {}", userId, e.getMessage());
            remove(userId, emitter);
            return false;
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        emitters.computeIfPresent(userId, (_, deque) -> {
            deque.remove(emitter);
            return deque.isEmpty() ? null : deque;
        });
    }
}
