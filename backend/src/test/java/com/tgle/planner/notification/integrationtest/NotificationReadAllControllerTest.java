package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.ApiPaths;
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

public class NotificationReadAllControllerTest extends BaseNotificationControllerTest {

    @Test
    void shouldReturnNoContentWhenMarkingAllUnreadAsRead() {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        notificationJpaRepository.saveAll(List.of(
                NotificationTestFactory.createUndread(1L, user),
                NotificationTestFactory.createUndread(2L, user),
                NotificationTestFactory.createUndread(3L, otherUser)
        ));

        markAllRead().expectStatus().isNoContent();

        assertThat(notificationJpaRepository.findAll())
                .extracting(n -> n.getRecipient().getId(), NotificationEntity::getReadAt)
                .containsExactlyInAnyOrder(
                        tuple(user.getId(), testClock.instant()),
                        tuple(user.getId(), testClock.instant()),
                        tuple(otherUser.getId(), null));
    }

    @Test
    void shouldReturnNoContentWhenMarkingAlreadyRead() {
        notificationJpaRepository.saveAll(List.of(
                NotificationTestFactory.createRead(1L, user),
                NotificationTestFactory.createRead(2L, user)
        ));

        markAllRead().expectStatus().isNoContent();

        assertThat(notificationJpaRepository.findAll())
                .extracting(NotificationEntity::getReadAt)
                .containsOnly(testClock.instant());
    }

    @Test
    void shouldReturnNoContentWhenNoUnreadNotifications() {
        markAllRead().expectStatus().isNoContent();
    }

    private RestTestClient.ResponseSpec markAllRead() {
        return restTestClient.patch()
                .uri(ApiPaths.NOTIFICATIONS + "/read-all")
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
