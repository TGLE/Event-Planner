package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.baseintegration.BaseNotificationStreamControllerTest;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@TestPropertySource(properties = "application.backend.notification.stream.sse-timeout=1500ms")
public class NotificationStreamDeliveryControllerTest extends BaseNotificationStreamControllerTest {

    @Autowired
    private NotificationManagementService notificationManagementService;

    private CompletableFuture<RestTestClient.ResponseSpec> streamFuture;

    @BeforeEach
    void setUpStream() {
        streamFuture = CompletableFuture.supplyAsync(this::stream);
        await().pollDelay(Duration.ofMillis(300))
                .until(() -> {
                    assertThat(streamFuture).isNotCompletedExceptionally();
                    return true;
                });
    }

    @Test
    void shouldReturnOkWhenPushingAfterCommitOnCreate() throws Exception {
        List<Notification> created = notificationManagementService.create(List.of(user.getId()), createData());
        awaitAsyncIdle();

        streamFuture.get(5, TimeUnit.SECONDS)
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(response -> assertThat(response)
                        .isNotNull()
                        .contains(":connected")
                        .contains("event:notification")
                        .contains("id:" + created.getFirst().getPublicId()));
    }

    @Test
    void shouldReturnOkWithoutPushingWhenTransactionRollsBack() throws Exception {
        assertThatThrownBy(() -> notificationManagementService.create(List.of(999999L), createData()))
                .isInstanceOf(DataIntegrityViolationException.class);
        awaitAsyncIdle();

        streamFuture.get(5, TimeUnit.SECONDS)
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(response -> assertThat(response)
                        .isNotNull()
                        .contains(":connected")
                        .doesNotContain("event:notification"));
    }

    private NotificationData createData() {
        return new NotificationData(
                "Test Notification",
                "Test message",
                NotificationType.EVENT_CANCELLED,
                NotificationResourceType.EVENT,
                1L
        );
    }
}
