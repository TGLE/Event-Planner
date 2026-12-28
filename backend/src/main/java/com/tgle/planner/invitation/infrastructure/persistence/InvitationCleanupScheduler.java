package com.tgle.planner.invitation.infrastructure.persistence;

import com.tgle.planner.invitation.application.service.InvitationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvitationCleanupScheduler {

    private final InvitationService invitationService;

    @Scheduled(cron = "${application.backend.invitation.cleanup-cron}")
    public void cleanupOldInvitations() {
        int deletedCount = invitationService.cleanupOldInvitations();
        if (deletedCount > 0) {
            log.info("Deleted {} old invitations", deletedCount);
        }
    }
}
