package com.tgle.planner.notification;

import com.tgle.planner.BaseIntegrationTest;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.infrastructure.NotificationCleanupScheduler;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.notification.infrastructure.persistence.repository.NotificationJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class NotificationCleanupSchedulerTest extends BaseIntegrationTest {

    @Autowired
    private NotificationCleanupScheduler notificationCleanupScheduler;

    @Autowired
    private NotificationJpaRepository notificationJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Test
    void shouldSucceedDeletingOnlyOldReadAndUndreadNotifications() {
        UserEntity recipient = userJpaRepository.save(UserTestFactory.createPrivateUser(1L, "John", "Doe"));
        Instant readCutoff = testClock.instant().minus(Duration.ofDays(30));
        Instant unreadCutoff = testClock.instant().minus(Duration.ofDays(90));

        testClock.setTime(unreadCutoff);
        notificationJpaRepository.save(NotificationTestFactory.createUndread(1L, recipient));

        testClock.setTime(unreadCutoff.plusSeconds(1));
        NotificationEntity recentUndread = notificationJpaRepository.save(
                NotificationTestFactory.createUndread(2L, recipient));

        testClock.reset();

        notificationJpaRepository.save(NotificationTestFactory.defaultBuilder(3L, recipient)
                .readAt(readCutoff).build());

        NotificationEntity recentRead = notificationJpaRepository.save(
                NotificationTestFactory.defaultBuilder(4L, recipient).readAt(readCutoff.plusSeconds(1)).build());

        notificationCleanupScheduler.cleanupOldNotifications();

        assertThat(notificationJpaRepository.findAll())
                .extracting(NotificationEntity::getId)
                .containsExactlyInAnyOrder(recentUndread.getId(), recentRead.getId());
    }
}
