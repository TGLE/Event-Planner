package com.tgle.planner.event.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventDatesEmbeddable;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import com.tgle.planner.event.presentation.search.EventSortOption;
import com.tgle.planner.user.infrastructure.persistence.UserJpaRepository;
import com.tgle.planner.util.JsonPage;
import com.tgle.planner.util.JwtTestUtil;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class PublicEventGetControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnResultWhenFindingOnlyPublishedPublicEvent() {
        eventJpaRepository.saveAll(List.of(
                EventTestFactory.createPublishedPublic(1L, organizer),
                EventTestFactory.createPublishedPrivate(2L, organizer),
                EventTestFactory.createDefault(3L, organizer),
                EventTestFactory.createFinishedPublic(4L, organizer),
                EventTestFactory.createCancelledPublic(5L, organizer),
                EventTestFactory.createDeletedPublishedPublic(6L, organizer)
        ));

        restTestClient.get()
                .uri(EVENT_PATH)
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .hasSize(1)
                            .extracting(PublicEventSummaryResponse::publicId)
                            .containsExactly(1L);
                });
    }

    @Nested
    class WhenFilteringPublishedPublicEvents {

        @Test
        void shouldReturnResultWhenFilteringBySearchTerm() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .title("The FESTIVAL of LEGENDS").build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .title("The Party").build(),
                    EventTestFactory.publishedPublicBuilder(3L, organizer)
                            .description("The festival closes soon!").build()
            ));

            getPublicEvents("search", "festival")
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
                        assertThat(response.getTotalElements()).isEqualTo(1);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByStartTime() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .startTime(TimeTestConfig.TEST_NOW.minus(Duration.ofDays(1))).build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .startTime(TimeTestConfig.TEST_NOW.plus(Duration.ofDays(1))).build()
            ));

            getPublicEvents("startsAfter", TimeTestConfig.TEST_NOW)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(1);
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
                        assertThat(response.getTotalElements()).isEqualTo(1);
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
                        assertThat(response.getTotalElements()).isEqualTo(1);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .containsExactly(2L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
            for (long publicId = 1; publicId <= 5; publicId++) {
                eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(publicId, organizer)
                        .dates(EventDatesEmbeddable.builder()
                                .publishedAt(TimeTestConfig.TEST_NOW.minus(Duration.ofDays(publicId)))
                                .build())
                        .build());
            }

            getPublicEvents("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicEventSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(5);
                        assertThat(response.getTotalPages()).isEqualTo(3);
                        assertThat(response.getContent())
                                .extracting(PublicEventSummaryResponse::publicId)
                                .hasSize(2)
                                .containsExactlyInAnyOrder(3L, 4L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByOldestFirst() {
            eventJpaRepository.saveAll(List.of(
                    EventTestFactory.publishedPublicBuilder(1L, organizer)
                            .dates(EventDatesEmbeddable.builder()
                                    .publishedAt(TimeTestConfig.TEST_NOW.minus(Duration.ofDays(2)))
                                    .build())
                            .build(),
                    EventTestFactory.publishedPublicBuilder(2L, organizer)
                            .dates(EventDatesEmbeddable.builder()
                                    .publishedAt(TimeTestConfig.TEST_NOW.minus(Duration.ofDays(1)))
                                    .build())
                            .build()
            ));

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
                        assertThat(response.getTotalElements()).isEqualTo(0);
                    });
        }
    }

    @Test
    void shouldReturnBadRequestWhenStartsAfterComesAfterStartsBefore() {
        getPublicEvents(
                "startsAfter", TimeTestConfig.TEST_NOW.plus(Duration.ofDays(2)),
                "startsBefore", TimeTestConfig.TEST_NOW.plus(Duration.ofDays(1))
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

    private RestTestClient.ResponseSpec getPublicEvents(Object... queryParams) {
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
                .exchange();
    }
}
