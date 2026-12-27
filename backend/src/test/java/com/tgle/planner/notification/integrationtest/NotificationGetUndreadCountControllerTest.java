package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.notification.baseintegration.BaseNotificationControllerTest;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.presentation.dto.response.UnreadCountResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class NotificationGetUndreadCountControllerTest extends BaseNotificationControllerTest {

    @Test
    void shouldReturnOkWhenFindingUndreadCountOfUndreadNotification() {
        UserEntity anotherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        notificationJpaRepository.saveAll(List.of(
                NotificationTestFactory.createRead(1L, user),
                NotificationTestFactory.createUndread(2L, user),
                NotificationTestFactory.createUndread(3L, anotherUser)
        ));

        getUnreadCount()
                .expectStatus().isOk()
                .expectBody(UnreadCountResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.count()).isEqualTo(1);
                });
    }

    private RestTestClient.ResponseSpec getUnreadCount() {
        return restTestClient.get()
                .uri(ApiPaths.NOTIFICATIONS + "/unread-count")
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
