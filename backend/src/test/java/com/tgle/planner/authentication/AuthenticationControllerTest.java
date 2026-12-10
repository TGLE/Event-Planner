package com.tgle.planner.authentication;

import static org.awaitility.Awaitility.await;
import static org.assertj.core.api.Assertions.assertThat;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseIntegrationTest;
import com.tgle.planner.authentication.presentation.dto.AuthenticationResponse;
import com.tgle.planner.authentication.presentation.dto.LoginRequest;
import com.tgle.planner.authentication.presentation.dto.RegisterRequest;
import com.tgle.planner.authentication.presentation.dto.VerifyOtpRequest;
import com.tgle.planner.core.dto.ApiResponse;
import com.tgle.planner.mailpit.MailpitInterface;
import com.tgle.planner.mailpit.MailpitMessageResponse;
import com.tgle.planner.mailpit.MailpitSummaryResponse;
import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.enums.Role;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AuthenticationControllerTest extends BaseIntegrationTest implements MailpitInterface {

    private static final String AUTH_PATH = ApiPaths.AUTH;
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b\\d{6}\\b");

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Test
    void shouldReturnOkRegisteringDefaultUser() {
        String firstName = "John";
        String lastName = "Doe";
        String userEmail = "JohnDoe@gmail.com";
        String userPassword = "password123";
        RegisterRequest request = new RegisterRequest(firstName, lastName, userEmail, userPassword, userPassword);

        register(request)
                .expectStatus().isOk();

        assertThat(userJpaRepository.findByEmail(userEmail))
                .hasValueSatisfying(user -> {
                    assertThat(user.getId()).isNotNull();
                    assertThat(user.getFirstName()).isEqualTo(firstName);
                    assertThat(user.getLastName()).isEqualTo(lastName);
                    assertThat(user.getEmail()).isEqualTo(userEmail);
                    assertThat(user.getPassword()).isNotEqualTo(userPassword);
                    assertThat(user.getRoles()).containsExactly(Role.USER);
                    assertThat(user.getVisibility()).isEqualTo(ProfileVisibility.PRIVATE);
                    assertThat(user.isEnabled()).isFalse();
                    assertThat(user.isLocked()).isFalse();
                });
    }

    @Test
    void shouldRegisterAndVerifyAndLoginUser() {
        String firstName = "John";
        String lastName = "Doe";
        String userEmail = "JohnDoe@gmail.com";
        String userPassword = "password123";
        RegisterRequest request = new RegisterRequest(firstName, lastName, userEmail, userPassword, userPassword);

        register(request)
                .expectStatus().isOk()
                .expectBody(ApiResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.message())
                            .isEqualTo("Verification code has been sent. Please verify your email");
                    assertThat(response.data()).isNull();
                });

        assertThat(userJpaRepository.findByEmail(userEmail))
                .hasValueSatisfying(user -> {
                    assertThat(user.getId()).isNotNull();
                    assertThat(user.getFirstName()).isEqualTo(firstName);
                    assertThat(user.getLastName()).isEqualTo(lastName);
                    assertThat(user.getEmail()).isEqualTo(userEmail);
                    assertThat(user.getPassword()).isNotEqualTo(userPassword);
                });

        AtomicReference<String> verificationCode = new AtomicReference<>();

        await().atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    MailpitSummaryResponse summary = getMailpitClient().get()
                            .uri("/api/v1/search?query={q}", "to:" + userEmail)
                            .retrieve()
                            .body(MailpitSummaryResponse.class);

                    assertThat(summary).isNotNull();
                    assertThat(summary.messages()).isNotEmpty();

                    MailpitSummaryResponse.MailpitMessage verificationEmail = summary.messages().stream()
                            .filter(message -> message.Subject().toLowerCase().contains("verify"))
                            .findFirst().orElseThrow(AssertionError::new);

                    assertThat(verificationEmail).isNotNull();

                    MailpitMessageResponse message = getMailpitClient().get()
                            .uri("/api/v1/message/{id}", verificationEmail.ID())
                            .retrieve()
                            .body(MailpitMessageResponse.class);

                    assertThat(message).isNotNull();
                    Matcher matcher = OTP_PATTERN.matcher(message.Text());
                    assertThat(matcher.find()).isTrue();
                    verificationCode.set(matcher.group());
                });

        VerifyOtpRequest verifyOtpRequest = new VerifyOtpRequest(userEmail, verificationCode.get());

        restTestClient.post()
                .uri(AUTH_PATH + "/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .body(verifyOtpRequest)
                .exchange()
                .expectStatus().isOk();

        LoginRequest loginRequest = new LoginRequest(userEmail, userPassword, true);
        String deviceId = UUID.randomUUID().toString();

        restTestClient.post()
                .uri(AUTH_PATH + "/login")
                .header("X-Device-Id", deviceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginRequest)
                .exchange()
                .expectStatus().isOk()
                .expectCookie()
                .value("refresh-token", value -> assertThat(value).isNotBlank())
                .expectBody(AuthenticationResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.accessToken()).isNotBlank();
                });
    }

    private RestTestClient.ResponseSpec register(RegisterRequest request) {
        return restTestClient.post()
                .uri(AUTH_PATH + "/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .exchange();
    }
}
