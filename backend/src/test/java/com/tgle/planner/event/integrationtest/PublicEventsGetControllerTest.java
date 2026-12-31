package com.tgle.planner.event.integrationtest;

import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.criteria.EventSortOption;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventDatesEmbeddable;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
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

public class PublicEventsGetControllerTest extends BaseEventControllerTest {

    private List<EventEntity> savedEvents = new ArrayList<>();
    private List<Long> expectedIds = new ArrayList<>();

    @Test
    void shouldReturnResultWhenFindingOnlyPublishedPublicEvent() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createPublishedPublic(1L, organizer),
                EventTestFactory.createPublishedPublic(2L, organizer),
                EventTestFactory.createPublishedPrivate(3L, organizer),
                EventTestFactory.createDefault(4L, organizer),
                EventTestFactory.createFinishedPublic(5L, organizer),
                EventTestFactory.createCancelledPublic(6L, organizer),
                EventTestFactory.createDeletedPublishedPublic(7L, organizer)
        ));

        expectedIds = List.of(1L, 2L);
        assertPublicEventsUnauthenticated(getPublicEvents(), expectedIds);
    }

    @Nested
    class FilteringPublishedPublicEventsTests {

        @Nested
        class SearchFilterTests {

            @BeforeEach
            void setUpPublishedPublicEvents() {
                eventJpaRepository.saveAll(List.of(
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
            }

            @Test
            void shouldReturnResultByTermsMatchingInTitleAndDescription() {
                expectedIds = List.of(1L, 3L);
                assertPublicEventsUnauthenticated(getPublicEvents("search", "festival"), expectedIds);
            }

            @Test
            void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
                expectedIds = List.of(1L, 2L);
                assertPublicEventsUnauthenticated(getPublicEvents("search", "outdoor legends"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByTitle() {
                expectedIds = List.of(1L, 2L);
                assertPublicEventsUnauthenticated(getPublicEvents("search", "-amazing"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByDescription() {
                expectedIds = List.of(1L, 2L);
                assertPublicEventsUnauthenticated(getPublicEvents("search", "-closes"), expectedIds);
            }

            @Test
            void shouldReturnResultWhenExcludingByTitleAndDescription() {
                expectedIds = List.of(3L);
                assertPublicEventsUnauthenticated(getPublicEvents("search", "the -OUTDOOR"), expectedIds);
            }
        }

        @Test
        void shouldReturnResultWhenFilteringByLocation() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .location("Rooftop").build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .location("pArTy house").build(),
                    EventTestFactory.publishedPublicBuilder(3L, organizer)
                            .location("Graveyard").build()
            ));

            expectedIds = List.of(2L);
            assertPublicEventsUnauthenticated(getPublicEvents("location", "party"), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByStartTime() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.minus(Duration.ofDays(1))).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.plus(Duration.ofDays(1))).build()
            ));

            expectedIds = List.of(2L);
            assertPublicEventsUnauthenticated(getPublicEvents("startsAfter", TestClock.DEFAULT_NOW), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByCapacity() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .capacity(50).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .capacity(100).build()
            ));

            expectedIds = List.of(2L);
            assertPublicEventsUnauthenticated(getPublicEvents("minCapacity", 75), expectedIds);
        }

        @Test
        void shouldReturnResultWhenFilteringByEntryType() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .entryType(EventEntryType.FREE).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .entryType(EventEntryType.TICKET_REQUIRED).build()
            ));

            expectedIds = List.of(2L);
            assertPublicEventsUnauthenticated(getPublicEvents("entryType", "TICKET_REQUIRED"), expectedIds);
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            assertPublicEventsUnauthenticated(getPublicEvents("search", "Empty"), List.of());
        }

        @Nested
        class SortingTests {

            @BeforeEach
            void setUpPublishedPublicEvents() {
                for (long publicId = 1; publicId <= 5; publicId++) {
                    testClock.advance(Duration.ofDays(1));
                    savedEvents.add(eventJpaRepository.save(EventTestFactory.createPublishedPublic(publicId, organizer)));
                }
                testClock.reset();
            }

            @Test
            void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
                expectedIds = List.of(3L, 4L);

                getPublicEvents("page", 1, "size", 2)
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getTotalElements()).isEqualTo(5);
                            assertThat(response.getTotalPages()).isEqualTo(3);
                            assertOrderedVisitorEvents(response.getContent(), expectedIds);
                        });
            }

            @Test
            void shouldReturnResultWhenSortingByOldestFirst() {
                expectedIds = List.of(1L, 2L, 3L, 4L, 5L);

                getPublicEvents("sortOption", EventSortOption.OLDEST)
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertOrderedVisitorEvents(response.getContent(), expectedIds);
                        });
            }

            private void assertOrderedVisitorEvents(List<PublicEventSummaryResponse> response, List<Long> expectedIds) {
                assertThat(response)
                        .satisfies(content -> assertThat(content)
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactlyElementsOf(expectedIds))
                        .allSatisfy(event -> {
                            assertThat(event.bookmarked()).isFalse();
                            assertThat(event.viewerRole()).isEqualTo(EventRole.VISITOR);
                        });
            }
        }
    }

    @Test
    void shouldReturnBadRequestWhenStartsAfterComesAfterStartsBefore() {
        getPublicEvents(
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
        getPublicEvents("minCapacity", 100, "maxCapacity", 50)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("capacityRange", "Invalid capacity range");
                });
    }

    @Nested
    class ViewingPublicEventsTests {
        private UserEntity participant;
        private EventEntity secondEvent;
        private EventEntity thirdEvent;

        @BeforeEach
        void setUpEvents() {
            event = savePublishedPublicEventWithAdvance(1L);
            secondEvent = savePublishedPublicEventWithAdvance(2L);
            thirdEvent = savePublishedPublicEventWithAdvance(3L);
            testClock.reset();
            participant = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            expectedIds = List.of(1L, 2L, 3L);
        }

        @Test
        void shouldReturnParticipantAndVisitorRoleWithMixedBookmarksForAuthenticatedUser() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            bookmarkJpaRepository.saveAll(List.of(
                    BookmarkTestFactory.createDefault(event, participant),
                    BookmarkTestFactory.createDefault(thirdEvent, participant)
            ));
            accessToken = accessTokenFor(participant);

            assertPublicEvents(
                    getPublicEventsAuthenticated(),
                    tuple(event.getPublicId(), EventRole.PARTICIPANT, true),
                    tuple(secondEvent.getPublicId(), EventRole.VISITOR, false),
                    tuple(thirdEvent.getPublicId(), EventRole.VISITOR, true)
            );
        }

        @Test
        void shouldReturnOwnerRoleWithMixedBookmarksForOrganizerOwnEvents() {
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(secondEvent, organizer));

            assertPublicEvents(getPublicEventsAuthenticated(), EventRole.ORGANIZER, expectedIds, Set.of(
                    secondEvent.getPublicId()));
        }

        @Test
        void shouldReturnVisitorRoleAndUnbookmarkedForAnonymousUser() {
            bookmarkJpaRepository.saveAll(List.of(
                    BookmarkTestFactory.createDefault(event, organizer),
                    BookmarkTestFactory.createDefault(secondEvent, participant)
            ));

            assertPublicEventsUnauthenticated(getPublicEvents(), expectedIds);
        }

        @Test
        void shouldReturnVisitorRoleAndUnbookmarkedForRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, participant));
            accessToken = accessTokenFor(participant);

            assertPublicEvents(getPublicEventsAuthenticated(), EventRole.VISITOR, expectedIds, Set.of());
        }

        @Test
        void shouldReturnRolesAndBookmarksShowingOnSecondPagePagination() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, participant));
            accessToken = accessTokenFor(participant);

            getPublicEventsAuthenticated("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(3);
                        assertThat(response.getTotalPages()).isEqualTo(2);
                        assertThat(response.getSize()).isEqualTo(2);
                        assertThat(response.getContent())
                                .extracting(
                                        PublicEventSummaryResponse::publicId,
                                        PublicEventSummaryResponse::viewerRole,
                                        PublicEventSummaryResponse::bookmarked
                                )
                                .containsExactly(tuple(1L, EventRole.PARTICIPANT, true));
                    });
        }

        private EventEntity savePublishedPublicEventWithAdvance(Long publicId) {
            EventEntity saved = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(publicId, organizer)
                    .dates(EventDatesEmbeddable.builder()
                            .publishedAt(testClock.instant())
                            .build())
                    .build());
            testClock.advance(Duration.ofDays(1));
            return saved;
        }
    }

    private void assertPublicEventsUnauthenticated(
            RestTestClient.ResponseSpec responseSpec, List<Long> expectedIds
    ) {
        assertPublicEvents(responseSpec, EventRole.VISITOR, expectedIds, Set.of());
    }

    private void assertPublicEvents(
            RestTestClient.ResponseSpec responseSpec, EventRole role, List<Long> expectedIds, Set<Long> bookmarkedIds
    ) {
        Tuple[] expectedTuples = expectedIds.stream()
                .map(publicId -> tuple(publicId, role, bookmarkedIds.contains(publicId)))
                .toArray(Tuple[]::new);
        assertPublicEvents(responseSpec, expectedTuples);
    }

    private void assertPublicEvents(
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

    private RestTestClient.ResponseSpec getPublicEvents(Object... queryParams) {
        return findPublicEvents(null, queryParams);
    }

    private RestTestClient.ResponseSpec getPublicEventsAuthenticated(Object... queryParams) {
        return findPublicEvents(accessToken, queryParams);
    }

    private RestTestClient.ResponseSpec findPublicEvents(String accessToken, Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(EVENT_PATH);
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
}
