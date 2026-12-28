package com.tgle.planner.token;

import com.tgle.planner.BaseIntegrationTest;
import com.tgle.planner.token.domain.TokenStatus;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.token.factory.TokenTestFactory;
import com.tgle.planner.token.infrastructure.TokenCleanupScheduler;
import com.tgle.planner.token.infrastructure.persistence.TokenEntity;
import com.tgle.planner.token.infrastructure.persistence.TokenJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TokenCleanupSchedulerTest extends BaseIntegrationTest {

    @Autowired
    private TokenCleanupScheduler tokenCleanupScheduler;

    @Autowired
    private TokenJpaRepository tokenJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Test
    void shouldSucceedDeletingExpiredTokensRegardlessOfStatus() {
        UserEntity user = userJpaRepository.save(UserTestFactory.createPrivateUser(1L, "John", "Doe"));

        TokenEntity unexpiredActive = TokenTestFactory.createActiveToken("token_1", user, TokenType.REFRESH);
        TokenEntity unexpiredUsed = TokenTestFactory.activeBuilder("token_2", user, TokenType.PASSWORD_RESET_VERIFIED)
                .status(TokenStatus.USED).build();

        tokenJpaRepository.saveAll(List.of(
                unexpiredActive, unexpiredUsed,
                TokenTestFactory.createExpiredToken("token_3", user, TokenType.EMAIL_VERIFY),
                TokenTestFactory.expiredBuilder("token_4", user, TokenType.PASSWORD_RESET)
                        .status(TokenStatus.REVOKED).build(),
                TokenTestFactory.expiredBuilder("token_5", user, TokenType.EMAIL_CHANGE)
                        .status(TokenStatus.USED).expiresAt(testClock.instant()).build()
        ));

        tokenCleanupScheduler.deleteExpiredTokens();
        assertThat(tokenJpaRepository.findAll())
                .extracting(TokenEntity::getId)
                .containsExactlyInAnyOrder(unexpiredActive.getId(), unexpiredUsed.getId());
    }
}
