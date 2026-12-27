package com.tgle.planner.notification.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.notification.baseintegration.BaseNotificationControllerTest;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.presentation.dto.response.NotificationResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class GetNotificationsControllerTest extends BaseNotificationControllerTest {

    @Nested
    class FilteringTests {

        @BeforeEach
        void setUpNotifications() {
            notificationJpaRepository.saveAll(List.of(
                    NotificationTestFactory.createRead(1L, user),
                    NotificationTestFactory.createUndread(2L, user)
            ));
        }

        @Test
        void shouldReturnResultWhenFindingOwnNotifications() {
            UserEntity anotherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

            notificationJpaRepository.saveAll(List.of(
                    NotificationTestFactory.createRead(3L, anotherUser),
                    NotificationTestFactory.defaultBuilder(4L, user)
                            .resourceType(null)
                            .resourcePublicId(null)
                            .build()
            ));

            getNotifications()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(NotificationResponse::publicId)
                                .containsExactly(4L, 2L, 1L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByUndread() {
            getNotifications("filter", "UNREAD")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(NotificationResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByRead() {
            getNotifications("filter", "READ")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(NotificationResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByAll() {
            getNotifications("filter", "ALL")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(NotificationResponse::publicId)
                                .containsExactlyInAnyOrder(1L, 2L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByPageNumberAndPageSizeAndNewestFirst() {
            getNotifications("page", 0, "size", 1)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(2);
                        assertThat(response.getTotalPages()).isEqualTo(2);
                        assertThat(response.getContent())
                                .extracting(NotificationResponse::publicId)
                                .containsExactly(2L);
                    });
        }
    }

    @Test
    void shouldReturnEmptyResultWhenFindingNoNotifications() {
        getNotifications()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<NotificationResponse>>() {})
                .value(response -> assertThat(response).isEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenInvalidFilterValue() {
        getNotifications("filter", "INVALID")
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("filter", "Invalid value 'INVALID'");
                });
    }

    private RestTestClient.ResponseSpec getNotifications(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ApiPaths.NOTIFICATIONS);
                    for (int i = 0; i < queryParams.length; i += 2) {
                        String key = String.valueOf(queryParams[i]);
                        String value = String.valueOf(queryParams[i + 1]);
                        uriBuilder.queryParam(key, value);
                    }
                    return uriBuilder.build();
                })
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
