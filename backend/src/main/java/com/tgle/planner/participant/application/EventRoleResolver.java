package com.tgle.planner.participant.application;

import com.tgle.planner.event.application.port.ParticipantChecker;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import jakarta.validation.constraints.Null;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.function.BooleanSupplier;

@Component
@RequiredArgsConstructor
public class EventRoleResolver {

    private final ParticipantChecker participantChecker;

    public Set<Long> joinedEventIds(@Nullable Long userId, Collection<Long> eventIds) {
        if (userId == null || eventIds.isEmpty()) {
            return Set.of();
        }
        return participantChecker.findJoinedEventIds(userId, eventIds);
    }

    public EventRole resolve(Long organizerId, Long eventId, @Nullable Long userId, Set<Long> joinedEventIds) {
        return resolve(organizerId, userId, () -> joinedEventIds.contains(eventId));
    }

    public EventRole resolve(Event event, @Nullable Long userId) {
        return resolve(event, userId, () -> participantChecker.isJoined(event.getId(), userId));
    }

    public EventRole resolve(Event event, @Nullable Long userId, BooleanSupplier isJoined) {
        return resolve(event.getOrganizerId(), userId, isJoined);
    }

    private EventRole resolve(Long organizerId, Long userId, BooleanSupplier isJoined) {
        if (userId == null) {
            return EventRole.VISITOR;
        }
        if (userId.equals(organizerId)) {
            return EventRole.OWNER;
        }
        return isJoined.getAsBoolean() ? EventRole.PARTICIPANT : EventRole.VISITOR;
    }
}
