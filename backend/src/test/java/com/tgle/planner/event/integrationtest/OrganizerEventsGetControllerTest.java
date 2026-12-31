package com.tgle.planner.event.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.criteria.EventSortOption;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.response.EventSummaryResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class OrganizerEventsGetControllerTest extends BaseEventControllerTest {

    private List<Long> expectedIds = new ArrayList<>();

    @Test
    void shouldReturnResultWhenFindingEventsRegardlessOfStatus() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createPublishedPublic(2L, organizer),
                EventTestFactory.createPublishedPrivate(3L, organizer),
                EventTestFactory.createCancelled(4L, organizer),
                EventTestFactory.createFinished(5L, organizer)
        ));

        expectedIds = List.of(1L, 2L, 3L, 4L, 5L);
        assertOrganizerEvents(getOrganizerEvents(), expectedIds);
    }

    @Test
    void shouldReturnResultWhenFindingEventBelongingToOrganizer() {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createDefault(2L, otherUser),
                EventTestFactory.createPublishedPublic(3L, otherUser)
        ));

        expectedIds = List.of(1L);
        assertOrganizerEvents(getOrganizerEvents(), expectedIds);
    }

    @Test
    void shouldReturnResultWhenFindingEventExcludingDeleted() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createDeleted(2L, organizer)
        ));

        expectedIds = List.of(1L);
        assertOrganizerEvents(getOrganizerEvents(), expectedIds);
    }

    @Test
    void shouldReturnResultWhenFindingEventsWithMixedBookmarks() {
        EventEntity draft = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        EventEntity bookmarkedDraft = eventJpaRepository.save(EventTestFactory.createDefault(2L, organizer));
        EventEntity published = eventJpaRepository.save(EventTestFactory.createPublishedPublic(3L, organizer));
        EventEntity bookmarkedPublished = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(4L, organizer));
        EventEntity deleted = eventJpaRepository.save(EventTestFactory.createDeleted(5L, organizer));
        EventEntity bookmarkedDeleted = eventJpaRepository.save(EventTestFactory.createDeleted(6L, organizer));

        List<EventEntity> bookmarkedEvents = List.of(bookmarkedDraft, bookmarkedPublished, bookmarkedDeleted);
        bookmarkJpaRepository.saveAll(bookmarkedEvents.stream()
                .map(saved -> BookmarkTestFactory.createDefault(saved, organizer))
                .toList());

        assertOrganizerEvents(
                getOrganizerEvents(),
                tuple(draft.getPublicId(), false),
                tuple(bookmarkedDraft.getPublicId(), true),
                tuple(published.getPublicId(), false),
                tuple(bookmarkedPublished.getPublicId(), true)
        );

        assertOrganizerEvents(
                getOrganizerEvents("state", EventState.DELETED),
                tuple(deleted.getPublicId(), false),
                tuple(bookmarkedDeleted.getPublicId(), true)
        );
    }

    @Nested
    class SearchFilterTests {

        @BeforeEach
        void setUpDraftEvents() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.defaultBuilder(1L, organizer)
                            .title("Spring Outdoor Party")
                            .description("Summer dawn tales").build(),
                    EventTestFactory.defaultBuilder(2L, organizer)
                            .title("Summer Outdoor Concert")
                            .description("Amazing night").build(),
                    EventTestFactory.defaultBuilder(3L, organizer)
                            .title("Winter Parade")
                            .description("sPrInG VACATION!").build()
                    ));
        }

        @Test
        void shouldReturnResultByTermsMatchingInTitleAndDescription() {
            expectedIds = List.of(1L, 3L);
            assertOrganizerEvents(getOrganizerEvents("search", "spring"), expectedIds);
        }

        @Test
        void shouldReturnResultWhenExcludingByTitleAndDescription() {
            expectedIds = List.of(1L);
            assertOrganizerEvents(getOrganizerEvents("search", "outdoor party"), expectedIds);
        }

        @Test
        void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
            expectedIds = List.of(1L);
            assertOrganizerEvents(getOrganizerEvents("search", "summer -concert"), expectedIds);
        }
    }

    @Nested
    class FilteringOrganizerEventsTests {

        @Test
        void shouldReturnResultWhenFilteringByLocation() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.defaultBuilder(1L, organizer)
                            .location("Summer Beach").build(),
                    EventTestFactory.defaultBuilder(2L, organizer)
                            .location("Autumn Beach").build(),
                    EventTestFactory.defaultBuilder(3L, organizer)
                            .location("SUMMER City").build()
            ));

            expectedIds = List.of(1L, 3L);
            assertOrganizerEvents(getOrganizerEvents("location", "summer"), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByVisibility() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPrivate(1L, organizer),
                    EventTestFactory.createPublishedPublic(2L, organizer)
            ));

            expectedIds = List.of(1L);
            assertOrganizerEvents(getOrganizerEvents("visibility", EventVisibility.PRIVATE), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByStatus() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createDefault(1L, organizer),
                    EventTestFactory.createPublishedPrivate(2L, organizer),
                    EventTestFactory.createPublishedPublic(3L, organizer)
            ));

            expectedIds = List.of(2L, 3L);
            assertOrganizerEvents(getOrganizerEvents("status", EventStatus.PUBLISHED), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByState() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createDefault(1L, organizer),
                    EventTestFactory.createDeleted(2L, organizer)
            ));

            expectedIds = List.of(2L);
            assertOrganizerEvents(getOrganizerEvents("state", EventState.DELETED), expectedIds);
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            assertOrganizerEvents(getOrganizerEvents("search", "Empty"), List.of());
        }
    }

    @Nested
    class SortingTests {

        @BeforeEach
        void setUpPublishedPublicEvents() {
            for (long publicId = 1; publicId <= 5; publicId++) {
                testClock.advance(Duration.ofDays(1));
                eventJpaRepository.save(EventTestFactory.createPublishedPublic(publicId, organizer));
            }
            testClock.reset();
        }

        @Test
        void shouldReturnResultWhenSortingByNewestFirst() {
            expectedIds = List.of(5L, 4L, 3L, 2L, 1L);

            getOrganizerEvents("sortOption", EventSortOption.NEWEST)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertOrderedOrganizerEvents(response.getContent(), expectedIds);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
            expectedIds = List.of(3L, 2L);

            getOrganizerEvents("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(5);
                        assertThat(response.getTotalPages()).isEqualTo(3);
                        assertOrderedOrganizerEvents(response.getContent(), expectedIds);
                    });
        }

        private void assertOrderedOrganizerEvents(List<EventSummaryResponse> response, List<Long> expectedIds) {
            assertThat(response)
                    .satisfies(content -> assertThat(content)
                            .extracting(EventSummaryResponse::publicId)
                            .containsExactlyElementsOf(expectedIds))
                    .allSatisfy(event -> assertThat(event.bookmarked()).isFalse());
        }
    }

    @Test
    void shouldReturnBadRequestWhenStartsAfterComesAfterStartsBefore() {
        getOrganizerEvents(
                "startsAfter", TestClock.DEFAULT_NOW.plus(Duration.ofDays(2)),
                "startsBefore", TestClock.DEFAULT_NOW.plus(Duration.ofDays(1))
        )
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry
                            ("timeSearchRange", "Invalid event start time range");
                });
    }

    @Test
    void shouldReturnBadRequestWhenMinCapacityIsGreaterThanMaxCapacity() {
        getOrganizerEvents("minCapacity", 100, "maxCapacity", 50)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("capacityRange", "Invalid capacity range");
                });
    }

    private void assertOrganizerEvents(
            RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds
    ) {
        assertOrganizerEvents(responseSpec, expectedIds, Set.of());
    }

    private void assertOrganizerEvents(
            RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds, Set<Long> bookmarkedIds
    ) {
        Tuple[] expectedTuples = expectedIds.stream()
                .map(publicId -> tuple(publicId, bookmarkedIds.contains(publicId)))
                .toArray(Tuple[]::new);
        assertOrganizerEvents(responseSpec, expectedTuples);
    }

    private void assertOrganizerEvents(
            RestTestClient.ResponseSpec responseSpec, Tuple... expectedEvents
    ) {
        responseSpec
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(
                                    EventSummaryResponse::publicId,
                                    EventSummaryResponse::bookmarked
                            )
                            .containsExactlyInAnyOrder(expectedEvents);
                });
    }

    private RestTestClient.ResponseSpec getOrganizerEvents(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ApiPaths.MY_EVENTS);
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
