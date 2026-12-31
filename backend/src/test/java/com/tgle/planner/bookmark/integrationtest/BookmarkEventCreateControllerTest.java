package com.tgle.planner.bookmark.integrationtest;

import com.tgle.planner.bookmark.baseintegration.BaseBookmarkControllerTest;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class BookmarkEventCreateControllerTest extends BaseBookmarkControllerTest {

    @Nested
    class UserIsOrganizerTests {

        @Test
        void shouldReturnNoContentWhenBookmarkingDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            bookmarkEvent().expectStatus().isNoContent();
            assertOnlyBookmark(organizer);
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingPublishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            bookmarkEvent().expectStatus().isNoContent();
            assertOnlyBookmark(organizer);
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            bookmarkEvent().expectStatus().isNoContent();
            assertOnlyBookmark(organizer);
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingFinishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));

            bookmarkEvent().expectStatus().isNoContent();
            assertOnlyBookmark(organizer);
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectConflict(bookmarkEvent(), "The event is deleted");
            assertNoBookmarkCreated();
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherAccessToken() {
            accessToken = accessTokenFor(user);
        }

        @Nested
        class UserIsVisitorTests {

            @Test
            void shouldReturnNoContentWhenBookmarkingPublishedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNoContentWhenBookmarkingCancelledPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNoContentWhenBookmarkingFinishedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNotFoundWhenBookmarkingDraftEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

                ErrorTestAssertions.expectNotFound(bookmarkEvent(), "Event");
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNotFoundWhenBookmarkingPublishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

                ErrorTestAssertions.expectNotFound(bookmarkEvent(), "Event");
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNotFoundWhenBookmarkingDeletedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));

                ErrorTestAssertions.expectNotFound(bookmarkEvent(), "Event");
                assertNoBookmarkCreated();
            }
        }

        @Nested
        class UserIsParticipantTests {

            @Test
            void shouldReturnNoContentWhenBookmarkingPublishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNoContentWhenBookmarkingCancelledPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNoContentWhenBookmarkingFinishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

                bookmarkEvent().expectStatus().isNoContent();
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNotFoundWhenBookmarkingPrivateEventAsRemoved() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));

                ErrorTestAssertions.expectNotFound(bookmarkEvent(), "Event");
                assertNoBookmarkCreated();
            }
        }
    }

    @Nested
    class PersistenceTests {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingAlreadyBookmarkedEvent() {
            bookmarkEvent().expectStatus().isNoContent();

            bookmark = bookmarkJpaRepository.findByEventIdAndUserId(event.getId(), organizer.getId()).orElseThrow();
            bookmarkEvent().expectStatus().isNoContent();

            assertThat(bookmarkJpaRepository.findAll())
                    .singleElement()
                    .satisfies(saved -> {
                        assertThat(saved.getId()).isEqualTo(bookmark.getId());
                        assertThat(saved.getEvent().getId()).isEqualTo(event.getId());
                        assertThat(saved.getUser().getId()).isEqualTo(organizer.getId());
                        assertThat(saved.getCreatedAt()).isEqualTo(bookmark.getCreatedAt());
                    });
        }

        @Test
        void shouldReturnNoContentWhenMultipleUsersBookmarkSameEvent() {
            bookmarkEvent().expectStatus().isNoContent();

            accessToken = accessTokenFor(user);
            bookmarkEvent().expectStatus().isNoContent();

            assertThat(bookmarkJpaRepository.findAll())
                    .allSatisfy(saved -> assertThat(saved.getEvent().getId()).isEqualTo(event.getId()))
                    .extracting(saved -> saved.getUser().getId())
                    .containsExactlyInAnyOrder(organizer.getId(), user.getId());
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            ErrorTestAssertions.expectNotFound(bookmarkEvent(999999L), "Event");
            assertNoBookmarkCreated();
        }
    }

    private RestTestClient.ResponseSpec bookmarkEvent() {
        return bookmarkEvent(event.getPublicId());
    }

    private RestTestClient.ResponseSpec bookmarkEvent(Long publicId) {
        return restTestClient.put()
                .uri(bookmarkPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
