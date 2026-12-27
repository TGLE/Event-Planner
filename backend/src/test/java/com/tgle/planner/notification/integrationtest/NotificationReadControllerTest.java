package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.notification.baseintegration.BaseNotificationControllerTest;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class NotificationReadControllerTest extends BaseNotificationControllerTest {

    @Test
    void shouldReturnNoContentWhenMarkingUndreadAsRead() {
        notification = NotificationTestFactory.createUndread(1L, user);
        NotificationEntity otherNotification = NotificationTestFactory.createUndread(2L, user);
        notificationJpaRepository.saveAll(List.of(notification, otherNotification));

        markRead().expectStatus().isNoContent();

        assertThat(notificationJpaRepository.findAll())
                .extracting(NotificationEntity::getId, NotificationEntity::getReadAt)
                .containsExactlyInAnyOrder(
                        tuple(notification.getId(), testClock.instant()),
                        tuple(otherNotification.getId(), null));
    }

    @Test
    void shouldReturnNoContentWhenMarkingAlreadyRead() {
        notification = notificationJpaRepository.save(NotificationTestFactory.createRead(1L, user));

        markRead().expectStatus().isNoContent();

        assertThat(notificationJpaRepository.findById(notification.getId()))
                .hasValueSatisfying(saved -> assertThat(saved.getReadAt()).isEqualTo(notification.getReadAt()));
    }

    @Test
    void shouldReturnNotFoundWhenMarkingNotificationFromAnotherUser() {
        UserEntity anotherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        notification = notificationJpaRepository.save(NotificationTestFactory.createUndread(1L, anotherUser));

        ErrorTestAssertions.expectNotFound(markRead(), "Notification");
    }

    @Test
    void shouldReturnNotFoundWhenNotificationDoesNotExist() {
        ErrorTestAssertions.expectNotFound(markRead(999999L), "Notification");
    }

    private RestTestClient.ResponseSpec markRead() {
        return markRead(notification.getPublicId());
    }

    private RestTestClient.ResponseSpec markRead(Long publicId) {
        return restTestClient.patch()
                .uri(ApiPaths.NOTIFICATIONS + "/" + publicId + "/read")
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
