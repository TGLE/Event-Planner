package com.tgle.planner.event.integrationtest.user;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.helpers.UserTestAssertions;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class UserEventGetControllerTest extends BaseEventControllerTest {

    @Nested
    class Filtering {
        private UserEntity targetUser;

        @BeforeEach
        void setUpPublicUser() {
            targetUser = userJpaRepository.save(
                    UserTestFactory.createPublicUser(2L, "Jane", "Doe")
            );
        }

        @Test
        void shouldReturnResultWhenFindingOnlyPublishedPublicEvent() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPublic(1L, targetUser),
                    EventTestFactory.createPublishedPrivate(2L, targetUser),
                    EventTestFactory.createPublishedPublic(3L, organizer),
                    EventTestFactory.createDraftPublic(4L, targetUser),
                    EventTestFactory.createCancelledPublic(5L, targetUser),
                    EventTestFactory.createFinishedPublic(6L, targetUser),
                    EventTestFactory.createDeletedPublishedPublic(7L, targetUser)
            ));

            getUserEvents(targetUser.getPublicId())
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringBySearchTerm() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, targetUser)
                            .title("The FESTIVAL of LEGENDS").build(),
                    EventTestFactory.publishedPublicBuilder(2L, targetUser)
                            .title("The Party").build(),
                    EventTestFactory.publishedPublicBuilder(3L, targetUser)
                            .description("The festival closes soon!").build()
            ));

            getUserEvents(targetUser.getPublicId(), "search", "festival")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(2);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(1L, 3L);
                    });
        }

        @Test
        void shouldReturnOkWhenIgnoringVisibilityAndStatusParameters() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPublic(1L, targetUser),
                    EventTestFactory.createPublishedPrivate(2L, targetUser),
                    EventTestFactory.createDraftPublic(3L, targetUser)
            ));

            getUserEvents(targetUser.getPublicId(), "visibility", "PRIVATE", "status", "DRAFT")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            getUserEvents(targetUser.getPublicId(), "search", "Empty")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(0);
                    });
        }
    }

    @Nested
    class Visibility {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnResultWhenProfileIsPrivateAndViewerIsOwner() {
            restTestClient.get()
                    .uri(userEventPath(organizer.getPublicId()))
                    .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnNotFoundForPrivateProfileAndNonOwnerViewer() {
            UserTestAssertions.expectProfileNotViewable(getUserEvents(organizer.getPublicId()));
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        UserTestAssertions.expectProfileNotViewable(getUserEvents(999999L));
    }

    private RestTestClient.ResponseSpec getUserEvents(Long userPublicId, Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(userEventPath(userPublicId));
                    for (int i = 0; i < queryParams.length; i += 2) {
                        String key = String.valueOf(queryParams[i]);
                        String value = String.valueOf(queryParams[i + 1]);
                        uriBuilder.queryParam(key, value);
                    }
                    return uriBuilder.build();
                })
                .exchange();
    }

    private RestTestClient.ResponseSpec getUserEvents(Long userPublicId) {
        return restTestClient.get()
                .uri(userEventPath(userPublicId))
                .exchange();
    }

    private String userEventPath(Long userPublicId) {
        return ApiPaths.USERS + "/" + userPublicId + "/events";
    }
}
