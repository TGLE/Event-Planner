package com.tgle.planner.invitation.factory;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

import java.time.Duration;

public final class InvitationTestFactory {

    private InvitationTestFactory() {}

    public static InvitationEntity createExpired(EventEntity event, UserEntity invitee) {
        return pendingBuilder(event, invitee)
                .expiresAt(TimeTestConfig.TEST_NOW.minus(Duration.ofDays(1)))
                .build();
    }

    public static InvitationEntity createAccepted(EventEntity event, UserEntity invitee) {
        return acceptedBuilder(event, invitee).build();
    }

    public static InvitationEntity createDeclined(EventEntity event, UserEntity invitee) {
        return declinedBuilder(event, invitee).build();
    }

    public static InvitationEntity createPending(EventEntity event, UserEntity invitee) {
        return pendingBuilder(event, invitee).build();
    }

    public static InvitationEntity.InvitationEntityBuilder acceptedBuilder(EventEntity event, UserEntity invitee) {
        return defaultBuilder(event, invitee, InvitationStatus.ACCEPTED);
    }

    public static InvitationEntity.InvitationEntityBuilder declinedBuilder(EventEntity event, UserEntity invitee) {
        return defaultBuilder(event, invitee, InvitationStatus.DECLINED);
    }

    public static InvitationEntity.InvitationEntityBuilder pendingBuilder(EventEntity event, UserEntity invitee) {
        return defaultBuilder(event, invitee, InvitationStatus.PENDING);
    }

    public static InvitationEntity.InvitationEntityBuilder defaultBuilder(
            EventEntity event, UserEntity invitee, InvitationStatus status
    ) {
        return InvitationEntity.builder()
                .event(event)
                .invitee(invitee)
                .status(status)
                .expiresAt(event.getStartTime());
    }
}
