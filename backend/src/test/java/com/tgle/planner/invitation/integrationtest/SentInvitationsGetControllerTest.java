package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.invitation.baseintegration.BaseOrganizerInvitationControllerTest;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.presentation.dto.response.SentInvitationSummaryResponse;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.from;

public class SentInvitationsGetControllerTest extends BaseOrganizerInvitationControllerTest {

    @Autowired
    private TimeTestConfig.TestClock testClock;

    @Nested
    class WhenUserIsOrganizer {

        @BeforeEach
        void setUpPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        }

        @Test
        void shouldReturnResultWhenFindingAllInvitationStatus() {
            UserEntity acceptedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Snow"));
            UserEntity declinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Pork"));
            UserEntity expiredUser = userJpaRepository.save(UserTestFactory.createPrivateUser(5L, "John", "Sad"));

            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            testClock.advance(Duration.ofDays(1));
            invitationJpaRepository.save(InvitationTestFactory.createAccepted(event, acceptedUser));
            testClock.advance(Duration.ofDays(1));
            invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, declinedUser));
            testClock.advance(Duration.ofDays(1));
            invitationJpaRepository.save(InvitationTestFactory.createExpired(event, expiredUser));
            testClock.reset();

            getSentInvitations()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<SentInvitationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(SentInvitationSummaryResponse::inviteePublicId)
                                .containsExactly(5L, 4L, 3L, 2L);

                        assertThat(response.getContent().getFirst())
                                .returns(expiredUser.getPublicId(), from(SentInvitationSummaryResponse::inviteePublicId))
                                .returns(expiredUser.getFirstName(), from(SentInvitationSummaryResponse::firstName))
                                .returns(expiredUser.getLastName(), from(SentInvitationSummaryResponse::lastName))
                                .returns(InvitationStatus.PENDING, from(SentInvitationSummaryResponse::status));
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPendingInvitationIgnoringExpired() {
            UserEntity expiredUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Snow"));

            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createExpired(event, expiredUser));

            getSentInvitations("filter", "PENDING")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<SentInvitationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(SentInvitationSummaryResponse::inviteePublicId)
                                .containsExactly(user.getPublicId());
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByExpiredInvitation() {
            UserEntity expiredUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Snow"));

            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createExpired(event, expiredUser));

            getSentInvitations("filter", "EXPIRED")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<SentInvitationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(SentInvitationSummaryResponse::inviteePublicId)
                                .containsExactly(expiredUser.getPublicId());
                    });
        }

        @Test
        void shouldReturnEmptyResultWhenNoInvitations() {
            getSentInvitations()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<SentInvitationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isZero();
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringByPageNumberAndPageSizeAndOldestFirst() {
            UserEntity newUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Snow"));
            UserEntity newestUser = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Pork"));

            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            testClock.advance(Duration.ofDays(1));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, newUser));
            testClock.advance(Duration.ofDays(1));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, newestUser));
            testClock.reset();

            getSentInvitations("page", 0, "size", 2, "sortOption", "OLDEST")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<SentInvitationSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(SentInvitationSummaryResponse::inviteePublicId)
                                .containsExactly(user.getPublicId(), newUser.getPublicId());
                    });
        }

        @Test
        void shouldReturnBadRequestWhenStatusIsInvalid() {
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

            getSentInvitations("filter", "INVALID")
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).extractingByKey("filter").asString()
                                .contains("Invalid value");
                    });
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(getSentInvitations(999999L));
        }
    }

    @Nested
    class WhenUserIsNotOrganizer {

        @BeforeEach
        void setUpOtherAccessToken() {
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventNotFound(getSentInvitations());
        }

        @Test
        void shouldReturnNotFoundForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventNotFound(getSentInvitations());
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateAsNonParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventNotFound(getSentInvitations());
        }

        @Test
        void shouldReturnForbiddenForPublishedPrivateAsParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventForbidden(getSentInvitations());
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventForbidden(getSentInvitations());
        }
    }

    private RestTestClient.ResponseSpec getSentInvitations(Object... queryParams) {
        return getSentInvitations(event.getPublicId(), queryParams);
    }

    private RestTestClient.ResponseSpec getSentInvitations(Long eventPublicId, Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(invitationPath(eventPublicId));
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
