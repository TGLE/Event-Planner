package com.tgle.planner.invitation.domain.model;

import com.tgle.planner.core.errorhandling.exception.ConflictException;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Invitation {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long eventId;
    private final Long inviteeId;
    private final String message;
    private final InvitationStatus status;
    private final Instant expiresAt;
    private final Instant respondedAt;

    @Builder(toBuilder = true)
    private Invitation(Long id, Long eventId, Long inviteeId, String message,
                       InvitationStatus status, Instant expiresAt, Instant respondedAt
    ) {
        this.id = id;
        this.eventId = Objects.requireNonNull(eventId, "Event ID must not be null");
        this.inviteeId = Objects.requireNonNull(inviteeId, "Invitee ID must not be null");
        this.message = message;
        this.status = status != null ? status : InvitationStatus.PENDING;
        this.expiresAt = Objects.requireNonNull(expiresAt, "Expiration time must not be null");
        this.respondedAt = respondedAt;
    }

    public static Invitation create(Long eventId, Long inviteeId, @Nullable String message, Instant expiresAt) {
        return Invitation.builder()
                .eventId(eventId)
                .inviteeId(inviteeId)
                .message(message)
                .status(InvitationStatus.PENDING)
                .expiresAt(expiresAt)
                .build();
    }

    public Invitation reinvite(@Nullable String message, Instant expiresAt, Instant now) {
        if (isActive(now)) {
            throw new ConflictException("User already has a pending invitation");
        }
        return toBuilder()
                .message(message)
                .status(InvitationStatus.PENDING)
                .expiresAt(expiresAt)
                .respondedAt(null)
                .build();
    }

    public Invitation accept(Instant now) {
        return respond(InvitationStatus.ACCEPTED, now);
    }

    public Invitation decline(Instant now) {
        return respond(InvitationStatus.DECLINED, now);
    }

    public boolean isActive(Instant now) {
        return isPending() && !isExpired(now);
    }

    public void ensureCanRevoke() {
        if (!isPending()) {
            throw new ConflictException("Only pending invitations can be revoked");
        }
    }

    private Invitation respond(InvitationStatus status, Instant now) {
        ensureCanRespond(now);
        return toBuilder()
                .status(status)
                .respondedAt(now)
                .build();
    }

    private void ensureCanRespond(Instant now) {
        if (!isPending()) {
            throw new ConflictException("Invitation has already been " + status.name().toLowerCase());
        }
        if (isExpired(now)) {
            throw new ConflictException("Invitation has expired");
        }
    }

    private boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    private boolean isPending() {
        return status == InvitationStatus.PENDING;
    }
}
