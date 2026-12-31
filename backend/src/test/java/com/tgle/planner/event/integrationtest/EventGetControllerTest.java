package com.tgle.planner.event.integrationtest;

import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventResponse;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class EventGetControllerTest extends BaseEventControllerTest {

    @Nested
    class UserIsOrganizerTests {

        @Test
        void shouldReturnOkForDraftPrivateWithBookmarked() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            assertOrganizerEvent(getEvent(accessToken), EventVisibility.PRIVATE, EventStatus.DRAFT,
                    EventState.ACTIVE, false, true);
        }

        @Test
        void shouldReturnOkForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            assertOrganizerEvent(getEvent(accessToken), EventVisibility.PUBLIC, EventStatus.DRAFT,
                    EventState.ACTIVE, false, false);
        }

        @Test
        void shouldReturnOkForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            assertOrganizerEvent(getEvent(accessToken), EventVisibility.PRIVATE, EventStatus.PUBLISHED,
                    EventState.ACTIVE, true, false);
        }

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            assertOrganizerEvent(getEvent(accessToken), EventVisibility.PUBLIC, EventStatus.PUBLISHED,
                    EventState.ACTIVE, true, false);
        }
    }

    @Nested
    class UserIsAnonymousTests {

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            assertPublicEvent(getEvent(), EventStatus.PUBLISHED, EventRole.VISITOR, false);
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            var response = assertPublicEvent(getEvent(), EventStatus.CANCELLED, EventRole.VISITOR, false);
            assertThat(response.dates().cancelledAt()).isNotNull();
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));

            var response = assertPublicEvent(getEvent(), EventStatus.FINISHED, EventRole.VISITOR, false);
            assertThat(response.dates().finishedAt()).isNotNull();
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(), "Event");
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(), "Event");
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(), "Event");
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
        void shouldReturnOkForPublishedPublicWithBookmarked() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

            assertPublicEvent(getEvent(accessToken), EventStatus.PUBLISHED, EventRole.VISITOR, true);
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            assertPublicEvent(getEvent(accessToken), EventStatus.CANCELLED, EventRole.VISITOR, false);
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));

            assertPublicEvent(getEvent(accessToken), EventStatus.FINISHED, EventRole.VISITOR, false);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
        }

        @Nested
        class UserIsParticipantTests {

            @Test
            void shouldReturnOkForPublishedPrivateWhenJoinedWithBookmarked() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
                bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                assertPublicEvent(getEvent(accessToken), EventStatus.PUBLISHED, EventRole.PARTICIPANT, true);
            }

            @Test
            void shouldReturnOkForCancelledPrivateWhenJoined() {
                event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                assertPublicEvent(getEvent(accessToken), EventStatus.CANCELLED, EventRole.PARTICIPANT, false);
            }

            @Test
            void shouldReturnNotFoundForDraftPrivateWhenJoined() {
                event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
            }

            @Test
            void shouldReturnNotFoundForDeletedPrivateWhenJoined() {
                event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
            }

            @Test
            void shouldReturnNotFoundForPublishedPrivateWhenRemoved() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));

                ErrorTestAssertions.expectNotFound(getEvent(accessToken), "Event");
            }
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(getEvent(accessToken, 999999L), "Event");
    }

    private void assertOrganizerEvent(
            RestTestClient.ResponseSpec responseSpec,
            EventVisibility expectedVisibility,
            EventStatus expectedStatus,
            EventState expectedState,
            boolean expectPublishedAt,
            boolean expectBookmarked
    ) {
        responseSpec
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(event.getPublicId());
                    assertThat(response.visibility()).isEqualTo(expectedVisibility);
                    assertThat(response.status()).isEqualTo(expectedStatus);
                    assertThat(response.state()).isEqualTo(expectedState);
                    assertThat(response.viewerRole()).isEqualTo(EventRole.ORGANIZER);
                    assertThat(response.bookmarked()).isEqualTo(expectBookmarked);
                    assertThat(response.dates()).isNotNull();
                    assertThat(response.dates().publishedAt() != null).isEqualTo(expectPublishedAt);
                });
    }

    private PublicEventResponse assertPublicEvent(
            RestTestClient.ResponseSpec responseSpec,
            EventStatus expectedStatus,
            EventRole expectedRole,
            boolean expectBookmarked
    ) {
        return responseSpec
                .expectStatus().isOk()
                .expectBody(PublicEventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(event.getPublicId());
                    assertThat(response.status()).isEqualTo(expectedStatus);
                    assertThat(response.viewerRole()).isEqualTo(expectedRole);
                    assertThat(response.bookmarked()).isEqualTo(expectBookmarked);
                    assertThat(response.dates()).isNotNull();
                    assertThat(response.dates().publishedAt()).isNotNull();
                })
                .returnResult()
                .getResponseBody();
    }

    private RestTestClient.ResponseSpec getEvent() {
        return getEvent(null);
    }

    private RestTestClient.ResponseSpec getEvent(String accessToken) {
        return getEvent(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getEvent(String accessToken, Long publicId) {
        return restTestClient.get()
                .uri(eventPath(publicId))
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }
}
