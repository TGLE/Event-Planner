package com.tgle.planner.user.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.user.baseintegration.BaseUserControllerTest;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.presentation.dto.response.PublicUserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class UserProfileGetControllerTest extends BaseUserControllerTest {

    @Nested
    class ProfileIsPublicTests {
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
            String otherAccessToken = accessTokenFor(3L);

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
    class ProfileIsPrivateTests {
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
            ErrorTestAssertions.expectNotFound(getProfile(targetUser.getPublicId()), "User");
        }

        @Test
        void shouldReturnNotFoundForNonOwnerViewer() {
            String otherAccessToken = accessTokenFor(3L);

            ErrorTestAssertions.expectNotFound(getProfile(targetUser.getPublicId(), otherAccessToken), "User");
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        ErrorTestAssertions.expectNotFound(getProfile(999999L), "User");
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
        return getProfile(publicId, null);
    }

    private RestTestClient.ResponseSpec getProfile(Long publicId, String accessToken) {
        return restTestClient.get()
                .uri(userPath(publicId))
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }
}
