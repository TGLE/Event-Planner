package com.tgle.planner.event.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class UserEventsGetControllerTest extends BaseEventControllerTest {

    private List<Long> expectedIds = new ArrayList<>();

    @Nested
    class FilteringUserEventsTests {

        @BeforeEach
        void setUpPublicUser() {
            user = userJpaRepository.save(UserTestFactory.createPublicUser(2L, "Jane", "Doe"));
        }

        @Test
        void shouldReturnResultWhenFindingOnlyPublishedPublicEvent() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPublic(1L, user),
                    EventTestFactory.createPublishedPrivate(2L, user),
                    EventTestFactory.createPublishedPublic(3L, organizer),
                    EventTestFactory.createDraftPublic(4L, user),
                    EventTestFactory.createCancelledPublic(5L, user),
                    EventTestFactory.createFinishedPublic(6L, user),
                    EventTestFactory.createDeletedPublishedPublic(7L, user)
            ));

            expectedIds = List.of(1L);
            assertUserEventsUnauthenticated(getUserEvents(user.getPublicId()), expectedIds);
        }

        @Nested
        class SearchFilterTests {

            @BeforeEach
            void setUpPublishedPublicEvents() {
                eventJpaRepository.saveAll(List.of(
                        EventTestFactory.publishedPublicBuilder(1L, user)
                                .title("Spring Outdoor Party")
                                .description("Summer dawn tales").build(),
                        EventTestFactory.publishedPublicBuilder(2L, user)
                                .title("Summer Outdoor Concert")
                                .description("Amazing night").build(),
                        EventTestFactory.publishedPublicBuilder(3L, user)
                                .title("Winter Parade")
                                .description("sPrInG VACATION!").build()
                ));
            }

            @Test
            void shouldReturnResultByTermsMatchingInTitleAndDescription() {
                getUserEvents(user.getPublicId(), "search", "spring")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(1L, 3L);
                        });

                expectedIds = List.of(1L, 3L);
                assertUserEventsUnauthenticated(getUserEvents(user.getPublicId(), "search", "spring"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByTitleAndDescription() {
                expectedIds = List.of(1L);
                assertUserEventsUnauthenticated(
                        getUserEvents(user.getPublicId(), "search", "outdoor party"), expectedIds);
            }

            @Test
            void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
                getUserEvents(user.getPublicId(), "search", "summer -concert")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactly(1L);
                        });

                expectedIds = List.of(1L);
                assertUserEventsUnauthenticated(
                        getUserEvents(user.getPublicId(), "search", "summer -concert"), expectedIds);
            }
        }

        @Test
        void shouldReturnOkWhenIgnoringVisibilityAndStatusParameters() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPublic(1L, user),
                    EventTestFactory.createPublishedPrivate(2L, user),
                    EventTestFactory.createDraftPublic(3L, user)
            ));

            getUserEvents(user.getPublicId(), "visibility", "PRIVATE", "status", "DRAFT")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });

            expectedIds = List.of(1L);
            assertUserEventsUnauthenticated(
                    getUserEvents(user.getPublicId(), "visibility", "PRIVATE", "status", "DRAFT"), expectedIds);
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            assertUserEventsUnauthenticated(getUserEvents(user.getPublicId(), "search", "Empty"), List.of());
        }
    }

    @Nested
    class ViewingUserEventsTests {

        private EventEntity firstEvent;
        private EventEntity secondEvent;

        @BeforeEach
        void setUpEvents() {
            user = userJpaRepository.save(UserTestFactory.createPublicUser(2L, "Jane", "Doe"));
            firstEvent = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, user));
            secondEvent = eventJpaRepository.save(EventTestFactory.createPublishedPublic(2L, user));
            expectedIds = List.of(1L, 2L);
        }

        @Test
        void shouldReturnOkWithMixedBookmarksForAuthenticatedViewer() {
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(firstEvent, organizer));

            assertUserEvents(getUserEventsAuthenticated(user.getPublicId()),
                    tuple(firstEvent.getPublicId(), EventRole.VISITOR, true),
                    tuple(secondEvent.getPublicId(), EventRole.VISITOR, false));
        }

        @Test
        void shouldReturnOkWithUnbookmarkedForAnonymousViewer() {
            bookmarkJpaRepository.saveAll(List.of(
                    BookmarkTestFactory.createDefault(firstEvent, organizer),
                    BookmarkTestFactory.createDefault(secondEvent, user)
            ));

            assertUserEventsUnauthenticated(getUserEvents(user.getPublicId()), expectedIds);
        }
    }

    @Nested
    class VisibilityTests {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnResultWhenProfileIsPrivateAndViewerIsOwner() {
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            assertUserEvents(getUserEventsAuthenticated(
                    organizer.getPublicId()), EventRole.ORGANIZER, List.of(1L), Set.of(1L));
        }

        @Test
        void shouldReturnNotFoundForPrivateProfileAndNonOwnerViewer() {
            ErrorTestAssertions.expectNotFound(getUserEvents(organizer.getPublicId()), "User");
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        ErrorTestAssertions.expectNotFound(getUserEvents(999999L), "User");
    }

    private void assertUserEventsUnauthenticated(
            RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds
    ) {
        assertUserEvents(responseSpec, EventRole.VISITOR, expectedIds, Set.of());
    }

    private void assertUserEvents(
            RestTestClient.ResponseSpec responseSpec, EventRole role, List<Long> expectedIds, Set<Long> bookmarkedIds
    ) {
        Tuple[] expectedTuples = expectedIds.stream()
                .map(publicId -> tuple(publicId, role, bookmarkedIds.contains(publicId)))
                .toArray(Tuple[]::new);
        assertUserEvents(responseSpec, expectedTuples);
    }

    private void assertUserEvents(
            RestTestClient.ResponseSpec responseSpec, Tuple... expectedEvents
    ) {
        responseSpec
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(
                                    PublicEventSummaryResponse::publicId,
                                    PublicEventSummaryResponse::viewerRole,
                                    PublicEventSummaryResponse::bookmarked
                            )
                            .containsExactlyInAnyOrder(expectedEvents);
                });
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
