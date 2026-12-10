package com.tgle.planner.participant.domain.model;

import com.tgle.planner.core.errorhandling.exception.EventAccessDeniedException;
import com.tgle.planner.core.errorhandling.exception.ConflictException;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Participant {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long eventId;
    private final Long userId;
    private final Long ticketTypeId;
    private final ParticipantStatus status;
    private final String checkInToken;
    private final Instant checkedInAt;

    @Builder(toBuilder = true)
    private Participant(Long id, Long eventId, Long userId, Long ticketTypeId,
                        ParticipantStatus status, String checkInToken, Instant checkedInAt
    ) {
        this.id = id;
        this.eventId = Objects.requireNonNull(eventId, "Event ID must not be null");
        this.userId = Objects.requireNonNull(userId, "User ID must not be null");
        this.ticketTypeId = ticketTypeId;
        this.status = Objects.requireNonNull(status, "Participant status is required");
        this.checkInToken = checkInToken;
        this.checkedInAt = checkedInAt;
    }

    public static Participant create(
            Long eventId,
            Long userId
    ) {
        return Participant.builder()
                .eventId(eventId)
                .userId(userId)
                .status(ParticipantStatus.JOINED)
                .build();
    }

    public Participant rejoin() {
        if (!isRemoved()) {
            throw new ConflictException("Only removed participants can be readmitted");
        }
        return toBuilder()
                .status(ParticipantStatus.JOINED)
                .build();
    }

    public static boolean isJoined(@Nullable Participant participant) {
        return participant != null && participant.isJoined();
    }

    public Participant remove() {
        if (!isJoined()) {
            throw new ConflictException("Participant has already been removed");
        }
        return toBuilder()
                .status(ParticipantStatus.REMOVED)
                .build();
    }

    public void ensureEligibleToJoin() {
        ensureNotJoined();
        if (isRemoved()) {
            throw new EventAccessDeniedException("You can no longer join this event");
        }
    }

    public void ensureNotJoined() {
        if (isJoined()) {
            throw new ConflictException("You have already joined this event");
        }
    }

    public boolean isJoined() {
        return status == ParticipantStatus.JOINED;
    }

    public boolean isRemoved() {
        return status == ParticipantStatus.REMOVED;
    }
}
