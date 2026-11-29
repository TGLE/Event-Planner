package com.tgle.planner.event.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.user.infrastructure.persistence.UserJpaRepository;
import com.tgle.planner.util.JwtTestUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class EventPublishControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkWhenDraftIsCompleted() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

        publish(accessToken)
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(response.dates().publishedAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(event.getDates().getPublishedAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });
    }

    @Test
    void shouldReturnBadRequestWhenRequiredFieldsAreMissing() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .location(null)
                .startTime(null)
                .endTime(null)
                .build());

        publish(accessToken)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.details())
                            .contains("Location is required")
                            .contains("Start time is required")
                            .contains("End time is required");
                });
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnConflictWhenEventIsAlreadyPublished() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            publish(accessToken)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.DATA_CONFLICT.getCode());
                        assertThat(response.details()).contains("The event is already published");
                    });
        }

        @Test
        void shouldReturnConflictWhenEventIsDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            publish(accessToken)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.DATA_CONFLICT.getCode());
                        assertThat(response.details()).contains("Cannot publish an event that is deleted");
                    });
        }

        @Test
        void shouldReturnConflictWhenEventIsNotDraft() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            publish(accessToken)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.DATA_CONFLICT.getCode());
                        assertThat(response.details()).contains("Only draft events can be published");
                    });
        }
    }

    @Nested
    class WhenUserIsNotOrganizer {
        private String otherAccessToken;

        @BeforeEach
        void setUpOtherUser() {
            otherAccessToken = createOtherUserAccessToken(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            EventTestAssertions.expectEventNotFound(publish(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(publish(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(publish(otherAccessToken));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(publish(otherAccessToken));
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        var response = restTestClient.post()
                .uri(publishEventPath(999999L))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();

        EventTestAssertions.expectEventNotFound(response);
    }

    private RestTestClient.ResponseSpec publish(String accessToken) {
        return restTestClient.post()
                .uri(publishEventPath(event.getPublicId()))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String publishEventPath(Long publicId) {
        return eventPath(publicId) + "/publish";
    }
}
