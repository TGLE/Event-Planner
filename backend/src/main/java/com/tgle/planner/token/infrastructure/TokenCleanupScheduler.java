package com.tgle.planner.token.infrastructure;

import com.tgle.planner.token.application.service.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
@Slf4j
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final TokenService tokenService;

    @Scheduled(cron = "${security.token.token-cleanup.cleanup-cron}")
    public void deleteExpiredTokens() {
        int deletedCount = tokenService.deleteExpiredTokens();
        if (deletedCount > 0) {
            log.info("Deleted {} expired tokens!", deletedCount);
        }
    }
}
