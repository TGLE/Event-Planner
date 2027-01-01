package com.tgle.planner.invitation;

import com.tgle.planner.BaseSchedulerIntegrationTest;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.infrastructure.InvitationCleanupScheduler;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class InvitationCleanupSchedulerTest extends BaseSchedulerIntegrationTest {

    @Autowired
    private InvitationCleanupScheduler invitationCleanupScheduler;

    @Test
    void shouldSucceedDeletingOnlyOldExpiredAndDeclinedInvitations() {
        UserEntity organizer = userJpaRepository.save(UserTestFactory.createPrivateUser(1L, "John", "Doe"));
        EventEntity event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        UserEntity user_1 = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "John", "Snow"));
        UserEntity user_2 = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Pork"));
        UserEntity user_3 = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Sad"));
        UserEntity user_4 = userJpaRepository.save(UserTestFactory.createPrivateUser(5L, "John", "Gold"));
        UserEntity user_5 = userJpaRepository.save(UserTestFactory.createPrivateUser(6L, "John", "Silver"));

        Instant cutoff = testClock.instant().minus(Duration.ofDays(14));

        InvitationEntity recentExpired = InvitationTestFactory.pendingBuilder(event, user_1)
                .expiresAt(cutoff.plusSeconds(1)).build();

        InvitationEntity recentDeclined = InvitationTestFactory.declinedBuilder(event, user_2)
                .expiresAt(cutoff.plus(Duration.ofDays(1)))
                .respondedAt(cutoff.plusSeconds(1)).build();

        InvitationEntity oldAccepted = InvitationTestFactory.acceptedBuilder(event, user_3)
                .expiresAt(cutoff.minus(Duration.ofDays(15)))
                .respondedAt(cutoff.minus(Duration.ofDays(15))).build();

        invitationJpaRepository.saveAll(List.of(
                recentExpired, recentDeclined, oldAccepted,
                InvitationTestFactory.pendingBuilder(event, user_4)
                        .expiresAt(cutoff).build(),
                InvitationTestFactory.declinedBuilder(event, user_5)
                        .expiresAt(cutoff.plus(Duration.ofDays(1)))
                        .respondedAt(cutoff.minusSeconds(1)).build()
        ));

        invitationCleanupScheduler.cleanupOldInvitations();

        assertThat(invitationJpaRepository.findAll())
                .extracting(InvitationEntity::getId)
                .containsExactlyInAnyOrder(recentExpired.getId(), recentDeclined.getId(), oldAccepted.getId());
    }
}
