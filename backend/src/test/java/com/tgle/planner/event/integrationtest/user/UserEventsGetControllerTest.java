package com.tgle.planner.event.integrationtest.user;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.helpers.UserTestAssertions;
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

public class UserEventsGetControllerTest extends BaseEventControllerTest {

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

        @Nested
        class SearchFilterTests {

            @BeforeEach
            void setUpPublishedPublicEvents() {
                eventJpaRepository.saveAll(List.of(
                        EventTestFactory.publishedPublicBuilder(1L, targetUser)
                                .title("Spring Outdoor Party")
                                .description("Summer dawn tales").build(),
                        EventTestFactory.publishedPublicBuilder(2L, targetUser)
                                .title("Summer Outdoor Concert")
                                .description("Amazing night").build(),
                        EventTestFactory.publishedPublicBuilder(3L, targetUser)
                                .title("Winter Parade")
                                .description("sPrInG VACATION!").build()
                ));
            }

            @Test
            void shouldReturnResultByTermsMatchingInTitleAndDescription() {
                getUserEvents(targetUser.getPublicId(), "search", "spring")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(1L, 3L);
                        });
            }

            @Test
            void shouldReturnResultWhenExcludingByTitleAndDescription() {
                getUserEvents(targetUser.getPublicId(), "search", "outdoor party")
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
            void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
                getUserEvents(targetUser.getPublicId(), "search", "summer -concert")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactly(1L);
                        });
            }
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
                        assertThat(response.getTotalElements()).isZero();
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
            getUserEventsAuthenticated(organizer.getPublicId())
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
            UserTestAssertions.expectProfileNotFound(getUserEvents(organizer.getPublicId()));
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        UserTestAssertions.expectProfileNotFound(getUserEvents(999999L));
    }

    private RestTestClient.ResponseSpec getUserEvents(Long userPublicId, Object... queryParams) {
        return getUserEvents(null, userPublicId, queryParams);
    }

    private RestTestClient.ResponseSpec getUserEventsAuthenticated(Long userPublicId, Object... queryParams) {
        return getUserEvents(accessToken, userPublicId, queryParams);
    }

    private RestTestClient.ResponseSpec getUserEvents(String accessToken, Long userPublicId, Object... queryParams) {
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
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }

    private String userEventPath(Long userPublicId) {
        return ApiPaths.USERS + "/" + userPublicId + "/events";
    }
}
