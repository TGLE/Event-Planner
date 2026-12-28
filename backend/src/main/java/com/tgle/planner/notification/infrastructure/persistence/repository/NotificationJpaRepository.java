package com.tgle.planner.notification.infrastructure.persistence.repository;

import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, Long>,
        JpaSpecificationExecutor<NotificationEntity> {

    Optional<NotificationEntity> findByPublicIdAndRecipientId(Long publicId, Long recipientId);
    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE NotificationEntity n
        SET n.readAt = :now, n.updatedAt = :now
        WHERE n.recipient.id = :recipientId AND n.readAt IS NULL
        """)
    void markAllRead(
            @Param("recipientId") Long recipientId,
            @Param("now")Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        DELETE FROM NotificationEntity n
        WHERE (n.readAt IS NOT NULL AND n.readAt <= :readNow)
        OR (n.readAt IS NULL AND n.createdAt <= :unreadNow)
        """)
    int deleteOldNotifications(
            @Param("readNow") Instant readNow,
            @Param("unreadNow") Instant unreadNow
    );
}
