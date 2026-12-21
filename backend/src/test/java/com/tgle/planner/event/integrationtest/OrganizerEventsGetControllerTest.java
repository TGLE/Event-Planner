package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.domain.search.EventSortOption;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.EventSummaryResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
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

public class OrganizerEventsGetControllerTest extends BaseEventControllerTest {

    private static final String MY_EVENT_PATH = EVENT_PATH + "/me";

    @Test
    void shouldReturnResultWhenFindingEventsRegardlessOfStatus() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createPublishedPublic(2L, organizer),
                EventTestFactory.createPublishedPrivate(3L, organizer),
                EventTestFactory.createCancelled(4L, organizer),
                EventTestFactory.createFinished(5L, organizer)
        ));

        getOrganizerEvents()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(EventSummaryResponse::publicId)
                            .containsExactlyInAnyOrder(1L, 2L, 3L, 4L, 5L);
                });
    }

    @Test
    void shouldReturnResultWhenFindingEventBelongingToOrganizer() {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createDefault(2L, otherUser),
                EventTestFactory.createPublishedPublic(3L, otherUser)
        ));

        getOrganizerEvents()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(EventSummaryResponse::publicId)
                            .containsExactly(1L);
                });
    }

    @Test
    void shouldReturnResultWhenFindingEventExcludingDeleted() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createDefault(1L, organizer),
                EventTestFactory.createDeleted(2L, organizer)
        ));

        getOrganizerEvents()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(EventSummaryResponse::publicId)
                            .containsExactly(1L);
                });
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
            getOrganizerEvents("search", "spring")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(1L, 3L);
                    });
        }

        @Test
        void shouldReturnResultWhenExcludingByTitleAndDescription() {
            getOrganizerEvents("search", "outdoor party")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnResultByMultipleTermsMatchingInTitlesAndDescriptions() {
            getOrganizerEvents("search", "summer -concert")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }
    }

    @Nested
    class WhenFilteringOrganizerEvents {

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

            getOrganizerEvents("location", "summer")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(1L, 3L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByVisibility() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createPublishedPrivate(1L, organizer),
                    EventTestFactory.createPublishedPublic(2L, organizer)
            ));

            getOrganizerEvents("visibility", EventVisibility.PRIVATE)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactly(1L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByStatus() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createDefault(1L, organizer),
                    EventTestFactory.createPublishedPrivate(2L, organizer),
                    EventTestFactory.createPublishedPublic(3L, organizer)
            ));

            getOrganizerEvents("status", EventStatus.PUBLISHED)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(2L, 3L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByState() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.createDefault(1L, organizer),
                    EventTestFactory.createDeleted(2L, organizer)
            ));

            getOrganizerEvents("state", EventState.DELETED)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByNewestFirst() {
            for (long publicId = 1; publicId <= 3; publicId++) {
                testClock.advance(Duration.ofDays(1));
                eventJpaRepository.save(EventTestFactory.createDefault(publicId, organizer));
            }
            testClock.reset();

            getOrganizerEvents("sortOption", EventSortOption.NEWEST)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<EventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(EventSummaryResponse::publicId)
                                .containsExactly(3L, 2L, 1L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
            for (long publicId = 1; publicId <= 5; publicId++) {
                testClock.advance(Duration.ofDays(1));
                eventJpaRepository.save(EventTestFactory.createDefault(publicId, organizer));
            }
            testClock.reset();

            getOrganizerEvents("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(5);
                        assertThat(response.getTotalPages()).isEqualTo(3);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactlyInAnyOrder(3L, 2L);
                    });
        }

        @Test
        void shouldReturnEmptyResultWhenNoEventsMatch() {
            getOrganizerEvents("search", "Empty")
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

    private RestTestClient.ResponseSpec getOrganizerEvents(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(MY_EVENT_PATH);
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

    private RestTestClient.ResponseSpec getOrganizerEvents() {
        return restTestClient.get()
                .uri(MY_EVENT_PATH)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
