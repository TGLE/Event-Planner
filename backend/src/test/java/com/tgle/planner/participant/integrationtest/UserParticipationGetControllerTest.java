package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.presentation.dto.response.ParticipationSummaryResponse;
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

import static org.assertj.core.api.Assertions.*;

public class UserParticipationGetControllerTest extends BaseParticipantControllerTest {

    @Test
    void shouldReturnResultWhenFindingDifferentParticipation() {
        EventEntity publishedPublic = EventTestFactory.createPublishedPublic(1L, organizer);
        EventEntity publishedPrivate = EventTestFactory.createPublishedPrivate(2L, organizer);
        EventEntity cancelled = EventTestFactory.createCancelled(3L, organizer);
        EventEntity finished = EventTestFactory.createFinished(4L, organizer);

        eventJpaRepository.saveAll(List.of(publishedPublic, publishedPrivate, finished, cancelled));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(publishedPublic, user),
                ParticipantTestFactory.createJoined(publishedPrivate, user),
                ParticipantTestFactory.createJoined(cancelled, user),
                ParticipantTestFactory.createJoined(finished, user)
        ));

        getParticipation()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ParticipationSummaryResponse::viewerRole, ParticipationSummaryResponse::status)
                            .containsExactlyInAnyOrder(
                                    tuple(EventRole.PARTICIPANT, EventStatus.PUBLISHED),
                                    tuple(EventRole.PARTICIPANT, EventStatus.PUBLISHED),
                                    tuple(EventRole.PARTICIPANT, EventStatus.CANCELLED),
                                    tuple(EventRole.PARTICIPANT, EventStatus.FINISHED)
                            );
                });
    }

    @Test
    void shouldReturnResultWhenFindingParticipationExcludingInvalidOnes() {
        UserEntity newUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
        event = EventTestFactory.createPublishedPrivate(1L, organizer);
        EventEntity draft = EventTestFactory.createDefault(2L, organizer);
        EventEntity deletedDraft = EventTestFactory.createDeleted(3L, organizer);
        EventEntity deletedPublishedPublic = EventTestFactory.createDeletedPublishedPublic(4L, organizer);
        EventEntity another = EventTestFactory.createPublishedPrivate(5L, organizer);
        EventEntity removed = EventTestFactory.createPublishedPrivate(6L, organizer);
        EventEntity own = EventTestFactory.createPublishedPrivate(7L, user);

        eventJpaRepository.saveAll(List.of(event, draft, deletedDraft, deletedPublishedPublic, another, removed, own));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, user),
                ParticipantTestFactory.createJoined(draft, user),
                ParticipantTestFactory.createJoined(deletedDraft, user),
                ParticipantTestFactory.createJoined(deletedPublishedPublic, user),
                ParticipantTestFactory.createJoined(another, newUser),
                ParticipantTestFactory.createRemoved(removed, user),
                ParticipantTestFactory.createJoined(own, user)
        ));

        getParticipation()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ParticipationSummaryResponse::eventPublicId)
                            .containsExactly(event.getPublicId());
                });
    }

    @Test
    void shouldReturnResultWhenFindingPastParticipation() {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .startTime(testClock.instant().minus(Duration.ofDays(1)))
                .endTime(testClock.instant().minus(Duration.ofDays(2)))
                .build());

        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

        getParticipation()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ParticipationSummaryResponse::eventPublicId)
                            .containsExactly(event.getPublicId());
                });
    }

    @Test
    void shouldReturnEmptyResultWhenFindingNoParticipation() {
        getParticipation()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent().isEmpty());
                });
    }

    @Test
    void shouldReturnResultWhenFindingParticipationWithMappedFieldsAndNullImage() {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .imagePath("events/image.jpg").build());
        EventEntity nullImage = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(2L, organizer)
                .imagePath(null).build());

        ParticipantEntity withImage = participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ParticipantEntity noImage = participantJpaRepository.save(ParticipantTestFactory.createJoined(nullImage, user));

        getParticipation()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(
                                    ParticipationSummaryResponse::eventPublicId,
                                    ParticipationSummaryResponse::joinedAt,
                                    ParticipationSummaryResponse::imageUrl
                            )
                            .containsExactlyInAnyOrder(
                                    tuple(event.getPublicId(), withImage.getCreatedAt(), event.getImagePath()),
                                    tuple(nullImage.getPublicId(), noImage.getCreatedAt(), null)
                            );
                });
    }

    @Nested
    class SortingTests {

        @BeforeEach
        void setUpParticipation() {
            event = EventTestFactory.createPublishedPrivate(1L, organizer);
            EventEntity newEvent = EventTestFactory.createPublishedPrivate(2L, organizer);
            EventEntity newestEvent = EventTestFactory.createPublishedPrivate(3L, organizer);
            eventJpaRepository.saveAll(List.of(event, newEvent, newestEvent));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, user),
                    ParticipantTestFactory.createJoined(newEvent, user),
                    ParticipantTestFactory.createJoined(newestEvent, user)
            ));
        }

        @Test
        void shouldReturnResultWhenSortingByOldestFirst() {
            getParticipation("sortOption", "OLDEST")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(ParticipationSummaryResponse::eventPublicId)
                                .containsExactly(1L, 2L, 3L);
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSize() {
            getParticipation("page", 1, "size", 2)
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<ParticipationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(ParticipationSummaryResponse::eventPublicId)
                                .containsExactly(1L);
                    });
        }
    }

    private RestTestClient.ResponseSpec getParticipation(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ApiPaths.MY_PARTICIPATION);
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
