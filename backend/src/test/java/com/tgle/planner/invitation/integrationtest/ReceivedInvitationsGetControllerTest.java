package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.invitation.baseintegration.BaseUserInvitationControllerTest;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.presentation.dto.response.ReceivedInvitationSummaryResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.from;

public class ReceivedInvitationsGetControllerTest extends BaseUserInvitationControllerTest {

    @Autowired
    private TimeTestConfig.TestClock testClock;

    @BeforeEach
    void setUpPublishedPrivateEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
    }

    @Test
    void shouldReturnResultWhenFindingOnlyActivePendingInvitations() {
        EventEntity newEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));
        EventEntity acceptedEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(3L, organizer));
        EventEntity declinedEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(4L, organizer));
        EventEntity expiredEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(5L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createPending(newEvent, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createAccepted(acceptedEvent, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createDeclined(declinedEvent, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createExpired(expiredEvent, user));
        testClock.reset();

        getReceivedInvitations()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(r -> r.event().publicId())
                            .containsExactly(newEvent.getPublicId(), event.getPublicId());

                    assertThat(response.getContent().getFirst())
                            .returns(InvitationStatus.PENDING, from(ReceivedInvitationSummaryResponse::status))
                            .returns(newEvent.getTitle(), from(r -> r.event().title()))
                            .returns(newEvent.getLocation(), from(r -> r.event().location()))
                            .returns(newEvent.getStartTime(), from(r -> r.event().startTime()))
                            .returns(newEvent.getEndTime(), from(r -> r.event().endTime()))
                            .returns(newEvent.getStatus(), from(r -> r.event().status()))
                            .returns(organizer.getPublicId(), from(r -> r.organizer().publicId()))
                            .returns(organizer.getFirstName(), from(r -> r.organizer().firstName()))
                            .returns(organizer.getLastName(), from(r -> r.organizer().lastName()));
                });
    }

    @Test
    void shouldReturnResultWhenFilteringForExpiredInvitation() {
        EventEntity expiredEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createExpired(expiredEvent, user));

        getReceivedInvitations("filter", "EXPIRED")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .hasSize(1)
                            .extracting(ReceivedInvitationSummaryResponse::expiresAt)
                            .allSatisfy(expiresAt -> assertThat(expiresAt).isBefore(TimeTestConfig.TEST_NOW));
                });
    }

    @Test
    void shouldReturnResultWhenFilteringForAcceptedInvitation() {
        EventEntity acceptedEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createAccepted(acceptedEvent, user));

        getReceivedInvitations("filter", "ACCEPTED")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ReceivedInvitationSummaryResponse::status)
                            .containsExactly(InvitationStatus.ACCEPTED);
                });
    }

    @Test
    void shouldReturnResultWhenFilteringForRejectedInvitation() {
        EventEntity declinedEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createDeclined(declinedEvent, user));

        getReceivedInvitations("filter", "DECLINED")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ReceivedInvitationSummaryResponse::status)
                            .containsExactly(InvitationStatus.DECLINED);
                });
    }

    @Test
    void shouldReturnResultWhenExcludingOtherUserAndDeletedEventInvitations() {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
        EventEntity deletedEvent = eventJpaRepository.save(EventTestFactory.createDeleted(2L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.pendingBuilder(event, user)
                .message("YOU GOT INVITED!")
                .build());
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, otherUser));
        invitationJpaRepository.save(InvitationTestFactory.createPending(deletedEvent, user));

        getReceivedInvitations()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ReceivedInvitationSummaryResponse::message)
                            .containsExactly("YOU GOT INVITED!");
                });
    }

    @Test
    void shouldReturnResultWhenFindingPendingAndCancelledEventInvitation() {
        EventEntity cancelledEvent = eventJpaRepository.save(EventTestFactory.createCancelled(2L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createPending(cancelledEvent, user));

        getReceivedInvitations()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(r -> r.event().status())
                            .containsExactlyInAnyOrder(EventStatus.PUBLISHED, EventStatus.CANCELLED);
                });
    }

    @Test
    void shouldReturnResultWhenFilteringByPageNumberAndPageSizeAndOldestFirst() {
        EventEntity newEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));
        EventEntity newestEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(3L, organizer));

        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createPending(newEvent, user));
        testClock.advance(Duration.ofDays(1));
        invitationJpaRepository.save(InvitationTestFactory.createPending(newestEvent, user));
        testClock.reset();

        getReceivedInvitations("page", 0, "size", 2, "sortOption", "OLDEST")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ReceivedInvitationSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(r -> r.event().publicId())
                            .containsExactly(event.getPublicId(), newEvent.getPublicId());
                });
    }

    @Test
    void shouldReturnBadRequestWhenStatusIsInvalid() {
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        getReceivedInvitations("filter", "INVALID")
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).extractingByKey("filter").asString()
                            .contains("Invalid value");
                });
    }

    private RestTestClient.ResponseSpec getReceivedInvitations(Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ApiPaths.MY_INVITATIONS);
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
