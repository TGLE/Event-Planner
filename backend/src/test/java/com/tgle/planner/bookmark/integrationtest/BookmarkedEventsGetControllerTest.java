package com.tgle.planner.bookmark.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.bookmark.baseintegration.BaseBookmarkControllerTest;
import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.criteria.EventSortOption;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class BookmarkedEventsGetControllerTest extends BaseBookmarkControllerTest {

    private List<EventEntity> savedEvents = new ArrayList<>();
    private List<Long> expectedIds = new ArrayList<>();

    @Nested
    class ViewableBookmarkedEventTests {

        @BeforeEach
        void setUpEvents() {
            savedEvents = eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createDefault(1L, organizer),
                    EventTestFactory.createPublishedPublic(2L, organizer),
                    EventTestFactory.createPublishedPrivate(3L, organizer),
                    EventTestFactory.createCancelledPublic(4L, organizer),
                    EventTestFactory.createFinished(5L, organizer),
                    EventTestFactory.createDeletedPublishedPublic(6L, organizer)
            ));
        }

        @Test
        void shouldReturnResultWhenFindingOnlyViewableBookmarkedEventsAsOrganizer() {
            bookmarkJpaRepository.saveAll(savedEvents.stream()
                    .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());

            expectedIds = List.of(1L, 2L, 3L, 4L, 5L);
            assertBookmarkedEventsAsOrganizer(getBookmarkedEvents(), expectedIds);
        }

        @Nested
        class UserIsNotOrganizerTests {

            @BeforeEach
            void setUpOtherAccessTokenAndBookmarks() {
                bookmarkJpaRepository.saveAll(savedEvents.stream()
                        .map(saved -> BookmarkTestFactory.createDefault(saved, user)).toList());
                accessToken = accessTokenFor(user);
            }

            @Test
            void shouldReturnResultWhenFindingViewableBookmarkedEventsWithMixedRolesForParticipant() {
                participantJpaRepository.saveAll(List.of(
                        ParticipantTestFactory.createJoined(savedEvents.get(2), user),
                        ParticipantTestFactory.createJoined(savedEvents.get(4), user)
                ));

                assertBookmarkedEvents(
                        getBookmarkedEvents(),
                        tuple(2L, EventRole.VISITOR, true),
                        tuple(3L, EventRole.PARTICIPANT, true),
                        tuple(4L, EventRole.VISITOR, true),
                        tuple(5L, EventRole.PARTICIPANT, true)
                );
            }

            @Test
            void shouldReturnResultWhenFindingOnlyViewableBookmarkedEventsForVisitor() {
                assertBookmarkedEventsAsVisitor(getBookmarkedEvents(), List.of(2L, 4L));
            }
        }

        @Test
        void shouldReturnEmptyResultWhenUserHasNoBookmarks() {
            accessToken = accessTokenFor(user);
            assertBookmarkedEventsAsVisitor(getBookmarkedEvents(), List.of());
        }
    }

    @Nested
    class FilteringBookmarkedEventsTests {

        @Nested
        class SearchFilterTests {

            @BeforeEach
            void setUpBookmarkedEvents() {
                savedEvents = eventJpaRepository.saveAll(List.of(
                        EventTestFactory.publishedPublicBuilder(1L, organizer)
                                .title("The FESTIVAL OF LEGENDS")
                                .description("Live outdoor party").build(),
                        EventTestFactory.publishedPublicBuilder(2L, organizer)
                                .title("The Outdoor Party")
                                .description("Legends gather tonight").build(),
                        EventTestFactory.publishedPublicBuilder(3L, organizer)
                                .title("Amazing Night")
                                .description("The festival closes soon!").build()
                ));

                bookmarkJpaRepository.saveAll(savedEvents.stream()
                        .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());
            }

            @Test
            void shouldReturnResultByTermsMatchingInTitleAndDescription() {
                expectedIds = List.of(1L, 3L);
                assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "festival"), expectedIds);
            }

            @Test
            void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
                expectedIds = List.of(1L, 2L);
                assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "outdoor legends"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByTitle() {
                expectedIds = List.of(1L, 2L);
                assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "-amazing"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByDescription() {
                expectedIds = List.of(1L, 2L);
                assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "-closes"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByTitleAndDescription() {
                expectedIds = List.of(3L);
                assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "the -OUTDOOR"), expectedIds);
            }
        }

        @Test
        void shouldReturnResultWhenFilteringByLocation() {
            savedEvents = eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .location("Rooftop").build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .location("pArTy house").build(),
                    EventTestFactory.publishedPublicBuilder(3L, organizer)
                            .location("Graveyard").build()
            ));

            bookmarkJpaRepository.saveAll(savedEvents.stream()
                    .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());

            expectedIds = List.of(2L);
            assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("location", "party"), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByStartTime() {
            savedEvents = eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.minus(Duration.ofDays(1))).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.plus(Duration.ofDays(1))).build()
            ));

            bookmarkJpaRepository.saveAll(savedEvents.stream()
                    .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());

            expectedIds = List.of(2L);
            assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("startsAfter", TestClock.DEFAULT_NOW), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByCapacity() {
            savedEvents = eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .capacity(50).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .capacity(100).build()
            ));

            bookmarkJpaRepository.saveAll(savedEvents.stream()
                    .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());

            expectedIds = List.of(2L);
            assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("minCapacity", 75), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByEntryType() {
            savedEvents = eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .entryType(EventEntryType.FREE).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .entryType(EventEntryType.TICKET_REQUIRED).build()
            ));

            bookmarkJpaRepository.saveAll(savedEvents.stream()
                    .map(saved -> BookmarkTestFactory.createDefault(saved, organizer)).toList());

            expectedIds = List.of(2L);
            assertBookmarkedEventsAsOrganizer(
                    getBookmarkedEvents("entryType", EventEntryType.TICKET_REQUIRED), expectedIds);
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            assertBookmarkedEventsAsOrganizer(getBookmarkedEvents("search", "Empty"), List.of());
        }

        @Nested
        class SortingTests {

            @BeforeEach
            void setUpBookmarkedEvents() {
                EventEntity event_1 = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
                testClock.advance(Duration.ofDays(1));
                EventEntity event_2 = eventJpaRepository.save(EventTestFactory.createPublishedPublic(2L, organizer));
                testClock.advance(Duration.ofDays(1));
                EventEntity event_3 = eventJpaRepository.save(EventTestFactory.createPublishedPublic(3L, organizer));
                testClock.reset();

                bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event_3, organizer));
                testClock.advance(Duration.ofDays(1));
                bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event_1, organizer));
                testClock.advance(Duration.ofDays(1));
                bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event_2, organizer));
                testClock.reset();
            }

            @Test
            void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
                expectedIds = List.of(3L);

                getBookmarkedEvents("page", 1, "size", 2)
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getTotalElements()).isEqualTo(3);
                            assertThat(response.getTotalPages()).isEqualTo(2);
                            assertOrderedOrganizerEvents(response.getContent(), expectedIds);
                        });
            }

            @Test
            void shouldReturnResultWhenSortingByOldestFirst() {
                expectedIds = List.of(3L, 1L, 2L);

                getBookmarkedEvents("sortOption", EventSortOption.OLDEST)
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertOrderedOrganizerEvents(response.getContent(), expectedIds);
                        });
            }

            private void assertOrderedOrganizerEvents(
                    List<PublicEventSummaryResponse> response, List<Long> expectedIds
            ) {
                assertThat(response)
                        .satisfies(content -> assertThat(content)
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactlyElementsOf(expectedIds))
                        .allSatisfy(event -> {
                            assertThat(event.bookmarked()).isTrue();
                            assertThat(event.viewerRole()).isEqualTo(EventRole.ORGANIZER);
                        });
            }
        }
    }

    @Test
    void shouldReturnBadRequestWhenStartsAfterComesAfterStartsBefore() {
        getBookmarkedEvents(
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
        getBookmarkedEvents("minCapacity", 100, "maxCapacity", 50)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("capacityRange", "Invalid capacity range");
                });
    }

    private void assertBookmarkedEventsAsVisitor(RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds) {
        assertBookmarkedEvents(responseSpec, EventRole.VISITOR, expectedIds);
    }

    private void assertBookmarkedEventsAsOrganizer(RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds) {
        assertBookmarkedEvents(responseSpec, EventRole.ORGANIZER, expectedIds);
    }

    private void assertBookmarkedEvents(
            RestTestClient.ResponseSpec responseSpec, EventRole role, List<Long> expectedIds
    ) {
        Tuple[] expectedTuples = expectedIds.stream()
                .map(publicId -> tuple(publicId, role, true))
                .toArray(Tuple[]::new);
        assertBookmarkedEvents(responseSpec, expectedTuples);
    }

    private void assertBookmarkedEvents(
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

    private RestTestClient.ResponseSpec getBookmarkedEvents(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ApiPaths.MY_BOOKMARKS);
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
