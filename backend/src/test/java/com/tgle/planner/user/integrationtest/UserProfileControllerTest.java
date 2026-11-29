package com.tgle.planner.user.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.helpers.UserTestAssertions;
import com.tgle.planner.user.baseintegration.BaseUserControllerTest;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.UserEntity;
import com.tgle.planner.user.presentation.dto.response.PublicUserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class UserProfileControllerTest extends BaseUserControllerTest {

    @Nested
    class WhenProfileIsPublic {
        private UserEntity targetUser;

        @BeforeEach
        void setUpPublicProfile() {
            targetUser = userJpaRepository.save(
                    UserTestFactory.createPublicUser(2L, "John", "Smith")
            );
        }

        @Test
        void shouldReturnOkForOwnerViewer() {
            getProfile(user.getPublicId(), accessToken)
                    .expectStatus().isOk()
                    .expectBody(PublicUserResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(1L);
                        assertThat(response.displayName()).isEqualTo("John Doe");
                    });
        }

        @Test
        void shouldReturnOkForAnonymousViewer() {
            getProfile(targetUser.getPublicId())
                    .expectStatus().isOk()
                    .expectBody(PublicUserResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(2L);
                        assertThat(response.displayName()).isEqualTo("John Smith");
                    });
        }

        @Test
        void shouldReturnOkForNonOwnerViewer() {
            String otherAccessToken = createOtherUserAccessToken(3L);

            getProfile(targetUser.getPublicId(), otherAccessToken)
                    .expectStatus().isOk()
                    .expectBody(PublicUserResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(2L);
                        assertThat(response.displayName()).isEqualTo("John Smith");
                    });
        }

        @Test
        void shouldNotExposePrivateFields() {
            getProfile(targetUser.getPublicId(), accessToken)
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.email").doesNotExist()
                    .jsonPath("$.password").doesNotExist()
                    .jsonPath("$.roles").doesNotExist();
        }
    }

    @Nested
    class WhenProfileIsPrivate {
        private UserEntity targetUser;

        @BeforeEach
        void setUpPrivateProfile() {
            targetUser = userJpaRepository.save(
                    UserTestFactory.createPrivateUser(2L, "John", "Smith")
            );
        }

        @Test
        void shouldReturnOkForOwnerViewer() {
            getProfile(user.getPublicId(), accessToken)
                    .expectStatus().isOk()
                    .expectBody(PublicUserResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(1L);
                        assertThat(response.displayName()).isEqualTo("John Doe");
                    });
        }

        @Test
        void shouldReturnNotFoundForAnonymousViewer() {
            UserTestAssertions.expectProfileNotViewable(getProfile(targetUser.getPublicId()));
        }

        @Test
        void shouldReturnNotFoundForNonOwnerViewer() {
            String otherAccessToken = createOtherUserAccessToken(3L);

            UserTestAssertions.expectProfileNotViewable(getProfile(targetUser.getPublicId(), otherAccessToken));
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        UserTestAssertions.expectProfileNotViewable(getProfile(999999L));
    }

    @Test
    void shouldReturnSameErrorForPrivateProfileAndUnknownUser() {
        ErrorResponse privateProfile = getProfile(user.getPublicId())
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .returnResult()
                .getResponseBody();

        ErrorResponse unknownProfile = getProfile(999999L)
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(privateProfile)
                .usingRecursiveComparison()
                .ignoringFields("timestamp")
                .isEqualTo(unknownProfile);
    }

    private RestTestClient.ResponseSpec getProfile(Long publicId) {
        return restTestClient.get()
                .uri(userPath(publicId))
                .exchange();
    }

    private RestTestClient.ResponseSpec getProfile(Long publicId, String accessToken) {
        return restTestClient.get()
                .uri(userPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
