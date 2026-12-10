package com.tgle.planner.participant.factory;

import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

public final class ParticipantTestFactory {

    private ParticipantTestFactory() {}

    public static ParticipantEntity createRemoved(EventEntity event, UserEntity user) {
        return defaultBuilder(event, user, ParticipantStatus.REMOVED).build();
    }

    public static ParticipantEntity createJoined(EventEntity event, UserEntity user) {
        return defaultBuilder(event, user, ParticipantStatus.JOINED).build();
    }

    public static ParticipantEntity.ParticipantEntityBuilder defaultBuilder(
            EventEntity event, UserEntity user, ParticipantStatus status
    ) {
        return ParticipantEntity.builder()
                .event(event)
                .user(user)
                .status(status);
    }
}
