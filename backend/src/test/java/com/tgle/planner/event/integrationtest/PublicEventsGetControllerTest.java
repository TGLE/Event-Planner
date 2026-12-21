package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.search.EventSortOption;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventDatesEmbeddable;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class PublicEventsGetControllerTest extends BaseEventControllerTest {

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

        getPublicEvents()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(PublicEventSummaryResponse::publicId)
                            .containsExactlyInAnyOrder(1L, 2L);
                });
    }

    @Nested
    class WhenFilteringPublishedPublicEvents {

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
                getPublicEvents("search", "festival")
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
            void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
                getPublicEvents("search", "outdoor legends")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(1L, 2L);
                        });
            }

            @Test
            void shouldReturnResultWhenExcludingByTitle() {
                getPublicEvents("search", "-amazing")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(1L, 2L);
                        });
            }

            @Test
            void shouldReturnResultWhenExcludingByDescription() {
                getPublicEvents("search", "-closes")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(1L, 2L);
                        });
            }

            @Test
            void shouldReturnResultWhenExcludingByTitleAndDescription() {
                getPublicEvents("search", "the -OUTDOOR")
                        .expectStatus().isOk()
                        .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                        .value(response -> {
                            assertThat(response).isNotNull();
                            assertThat(response.getContent())
                                    .extracting(PublicEventSummaryResponse::publicId)
                                    .containsExactlyInAnyOrder(3L);
                        });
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

            getPublicEvents("location", "party")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByStartTime() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.minus(Duration.ofDays(1))).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .startTime(TestClock.DEFAULT_NOW.plus(Duration.ofDays(1))).build()
            ));

            getPublicEvents("startsAfter", TestClock.DEFAULT_NOW)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByCapacity() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .capacity(50).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .capacity(100).build()
            ));

            getPublicEvents("minCapacity", 75)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByEntryType() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .entryType(EventEntryType.FREE).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .entryType(EventEntryType.TICKET_REQUIRED).build()
            ));

            getPublicEvents("entryType", EventEntryType.TICKET_REQUIRED)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
            for (long publicId = 1; publicId <= 5; publicId++) {
                testClock.advance(Duration.ofDays(1));
                eventJpaRepository.save(EventTestFactory.createPublishedPublic(publicId, organizer));
            }
            testClock.reset();

            getPublicEvents("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(5);
                        assertThat(response.getTotalPages()).isEqualTo(3);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(3L, 4L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByOldestFirst() {
            for (long publicId = 1; publicId <= 2; publicId++) {
                testClock.advance(Duration.ofDays(1));
                eventJpaRepository.save(EventTestFactory.createPublishedPublic(publicId, organizer));
            }
            testClock.reset();

            getPublicEvents("sortOption", EventSortOption.OLDEST)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(1L, 2L);
                    });
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            getPublicEvents("search", "Empty")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isZero();
                    });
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
    class WhenViewingPublicEvents {
        private UserEntity participant;
        private EventEntity secondEvent;
        private EventEntity thirdEvent;

        @BeforeEach
        void setUpEvents() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .dates(EventDatesEmbeddable.builder()
                            .publishedAt(testClock.instant())
                            .build())
                    .build());
            testClock.advance(Duration.ofDays(1));
            secondEvent = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(2L, organizer)
                    .dates(EventDatesEmbeddable.builder()
                            .publishedAt(testClock.instant())
                            .build())
                    .build());
            testClock.advance(Duration.ofDays(1));
            thirdEvent = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(3L, organizer)
                    .dates(EventDatesEmbeddable.builder()
                            .publishedAt(testClock.instant())
                            .build())
                    .build());
            testClock.reset();
            participant = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        }

        @Test
        void shouldReturnParticipantAndVisitorRoleForJoinedAndUnjoinedEvents() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            accessToken = accessTokenFor(participant);
            getPublicEventsAuthenticated()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId, PublicEventSummaryResponse::viewerRole)
                                .containsExactlyInAnyOrder(
                                        tuple(event.getPublicId(), EventRole.PARTICIPANT),
                                        tuple(secondEvent.getPublicId(), EventRole.VISITOR),
                                        tuple(thirdEvent.getPublicId(), EventRole.VISITOR)
                                );
                    });
        }

        @Test
        void shouldReturnOwnerRoleForOrganizerOwnEvents() {
            getPublicEventsAuthenticated()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .hasSize(3)
                                .extracting(PublicEventSummaryResponse::viewerRole)
                                .containsOnly(EventRole.ORGANIZER);
                    });
        }

        @Test
        void shouldReturnVisitorRoleForAnonymousUser() {
            getPublicEvents()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .hasSize(3)
                                .extracting(PublicEventSummaryResponse::viewerRole)
                                .containsOnly(EventRole.VISITOR);
                    });
        }

        @Test
        void shouldReturnVisitorRoleForRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, participant));
            accessToken = accessTokenFor(participant);
            getPublicEventsAuthenticated()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .hasSize(3)
                                .extracting(PublicEventSummaryResponse::viewerRole)
                                .containsOnly(EventRole.VISITOR);
                    });
        }

        @Test
        void shouldReturnRolesShowingOnSecondPagePagination() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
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
                                .extracting(PublicEventSummaryResponse::publicId, PublicEventSummaryResponse::viewerRole)
                                .containsExactly(tuple(1L, EventRole.PARTICIPANT));
                    });
        }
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
