package com.tgle.planner.event.integrationtest.image;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventImageControllerTest;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class EventImageGetControllerTest extends BaseEventImageControllerTest {

    @Nested
    class UserIsOrganizerTests {

        @Test
        void shouldReturnOkForDraftPrivate() {
            event = saveEventWithImage(EventTestFactory.defaultBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForDraftPublic() {
            event = saveEventWithImage(EventTestFactory.defaultPublicBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForPublishedPrivate() {
            event = saveEventWithImage(EventTestFactory.publishedBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = saveEventWithImage(EventTestFactory.publishedPublicBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForCancelledPrivate() {
            event = saveEventWithImage(EventTestFactory.cancelledBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForFinishedPrivate() {
            event = saveEventWithImage(EventTestFactory.finishedBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForDeleted() {
            event = saveEventWithImage(EventTestFactory.deletedBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }
    }

    @Nested
    class UserIsAnonymousTests {

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = saveEventWithImage(EventTestFactory.publishedPublicBuilder(1L, organizer));

            expectEventImage(getEventImage());
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = saveEventWithImage(EventTestFactory.cancelledPublicBuilder(1L, organizer));

            expectEventImage(getEventImage());
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = saveEventWithImage(EventTestFactory.finishedPublicBuilder(1L, organizer));

            expectEventImage(getEventImage());
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = saveEventWithImage(EventTestFactory.defaultPublicBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImage(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = saveEventWithImage(EventTestFactory.publishedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImage(), "Event");
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = saveEventWithImage(EventTestFactory.cancelledBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImage(), "Event");
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = saveEventWithImage(EventTestFactory.finishedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImage(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = saveEventWithImage(EventTestFactory.deletedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImage(), "Event");
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherUser() {
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = saveEventWithImage(EventTestFactory.publishedPublicBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = saveEventWithImage(EventTestFactory.cancelledPublicBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = saveEventWithImage(EventTestFactory.finishedPublicBuilder(1L, organizer));

            expectEventImage(getEventImageAuthenticated());
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = saveEventWithImage(EventTestFactory.defaultBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = saveEventWithImage(EventTestFactory.defaultPublicBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = saveEventWithImage(EventTestFactory.publishedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = saveEventWithImage(EventTestFactory.cancelledBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = saveEventWithImage(EventTestFactory.finishedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = saveEventWithImage(EventTestFactory.deletedBuilder(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }

        @Test
        void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectNotFound(getEventImageAuthenticated(), "Event");
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(getEventImage(accessToken, 999999L), "Event");
    }

    @Test
    void shouldReturnNotFoundWhenEventHasNoImage() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

        getEventImage()
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND.getCode());
                    assertThat(response.details()).contains("Image could not be found");
                });
    }

    @Test
    void shouldReturnNotFoundWhenImageFileDoesNotExist() {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .imagePath("events/1/image.jpg")
                .build());

        getEventImage()
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND.getCode());
                    assertThat(response.details()).contains("Image could not be found");
                });
    }

    private void expectEventImage(RestTestClient.ResponseSpec responseSpec) {
        expectEventImage(responseSpec, image);
    }

    private void expectEventImage(RestTestClient.ResponseSpec responseSpec, byte[] image) {
        responseSpec
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.IMAGE_JPEG)
                .expectBody(byte[].class)
                .value(bytes -> assertThat(bytes).isEqualTo(image));
    }

    private RestTestClient.ResponseSpec getEventImage() {
        return getEventImage(null, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getEventImageAuthenticated() {
        return getEventImage(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getEventImage(String accessToken, Long publicId) {
        return restTestClient.get()
                .uri(eventImagePath(publicId))
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }
}
