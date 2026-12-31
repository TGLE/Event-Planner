package com.tgle.planner.bookmark.integrationtest;

import com.tgle.planner.bookmark.baseintegration.BaseBookmarkControllerTest;
import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

public class BookmarkEventDeleteControllerTest extends BaseBookmarkControllerTest {

    @Nested
    class UserIsOrganizerTests {

        @Test
        void shouldReturnNoContentWhenUnbookmarkingDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingPublishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingFinishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));

            ErrorTestAssertions.expectConflict(unbookmarkEvent(), "The event is deleted");
            assertOnlyBookmark(organizer);
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingEventNotBookmarked() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            unbookmarkEvent().expectStatus().isNoContent();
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
            void shouldReturnNoContentWhenUnbookmarkingPublishedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNoContentWhenUnbookmarkingCancelledPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNoContentWhenUnbookmarkingFinishedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNotFoundWhenUnbookmarkingDraftEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                ErrorTestAssertions.expectNotFound(unbookmarkEvent(), "Event");
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNotFoundWhenUnbookmarkingPublishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                ErrorTestAssertions.expectNotFound(unbookmarkEvent(), "Event");
                assertOnlyBookmark(user);
            }

            @Test
            void shouldReturnNotFoundWhenUnbookmarkingDeletedPublicEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                ErrorTestAssertions.expectNotFound(unbookmarkEvent(), "Event");
                assertOnlyBookmark(user);
            }
        }

        @Nested
        class UserIsParticipantTests {

            @Test
            void shouldReturnNoContentWhenUnbookmarkingPublishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNoContentWhenUnbookmarkingCancelledPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNoContentWhenUnbookmarkingFinishedPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                unbookmarkEvent().expectStatus().isNoContent();
                assertNoBookmarkCreated();
            }

            @Test
            void shouldReturnNotFoundWhenUnbookmarkingPrivateEventAsRemoved() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
                bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

                ErrorTestAssertions.expectNotFound(unbookmarkEvent(), "Event");
                assertOnlyBookmark(user);
            }
        }
    }

    @Nested
    class PersistenceTests {

        @BeforeEach
        void setUpPublishedPublicBookmark() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, organizer));
        }

        @Test
        void shouldReturnNoContentWhenUnbookmarkingEventTwice() {
            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();

            unbookmarkEvent().expectStatus().isNoContent();
            assertNoBookmarkCreated();
        }

        @Test
        void shouldReturnNoContentWhenBookmarkingExcludingOtherUserBookmarks() {
            bookmark = bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, user));

            unbookmarkEvent().expectStatus().isNoContent();
            assertOnlyBookmark(user);
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            ErrorTestAssertions.expectNotFound(unbookmarkEvent(999999L), "Event");
            assertOnlyBookmark(organizer);
        }
    }

    private RestTestClient.ResponseSpec unbookmarkEvent() {
        return unbookmarkEvent(event.getPublicId());
    }

    private RestTestClient.ResponseSpec unbookmarkEvent(Long publicId) {
        return restTestClient.delete()
                .uri(bookmarkPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
