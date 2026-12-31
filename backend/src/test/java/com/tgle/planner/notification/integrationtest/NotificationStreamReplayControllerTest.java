package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.notification.baseintegration.BaseNotificationStreamControllerTest;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "application.backend.notification.stream.sse-timeout=200ms")
public class NotificationStreamReplayControllerTest extends BaseNotificationStreamControllerTest {

    @Test
    void shouldReturnOkWhenOpeningStreamWithEventStreamAndNoCacheHeaders() {
        awaitAsyncIdle();

        stream()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM_VALUE)
                .expectHeader().value(HttpHeaders.CACHE_CONTROL, cache ->
                        assertThat(cache).containsIgnoringCase("no-cache"))
                .expectBody(String.class)
                .value(response -> assertThat(response).contains(":connected"));
    }

    @Test
    void shouldReturnOkWhenReplayingOnlyNotificationsAfterLastEventIdByOldestFirst() {
        notification = NotificationTestFactory.createUndread(1L, user);

        notificationJpaRepository.saveAll(List.of(
                notification,
                NotificationTestFactory.createUndread(2L, user),
                NotificationTestFactory.createUndread(3L, user)
        ));
        awaitAsyncIdle();

        stream(notification.getPublicId())
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(response -> assertThat(response)
                        .isNotNull()
                        .doesNotContain("id:1\n")
                        .containsSubsequence("id:2", "id:3"));
    }

    @Test
    void shouldReturnOkWhenIgnoringNonNumericLastEventId() {
        notificationJpaRepository.save(NotificationTestFactory.createUndread(1L, user));
        awaitAsyncIdle();

        stream("invalid")
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(response -> assertThat(response)
                        .isNotNull()
                        .contains(":connected")
                        .doesNotContain("id:1\n"));
    }

    @Test
    void shouldReturnOkWhenReplayingOnlyUsersOwnNotifications() {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        notificationJpaRepository.saveAll(List.of(
                NotificationTestFactory.createUndread(2L, user),
                NotificationTestFactory.createUndread(3L, otherUser)
        ));
        awaitAsyncIdle();

        stream(1L)
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(response -> assertThat(response)
                        .isNotNull()
                        .contains("id:2")
                        .doesNotContain("id:3"));
    }
}
