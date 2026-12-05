package com.tgle.planner.invitation.domain.model;

import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Invitation {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long eventId;
    private final Long inviteeId;
    @Builder.Default
    private final InvitationStatus status = InvitationStatus.PENDING;
    private final String message;
    private final Instant respondedAt;

    public static Invitation create(Long eventId, Long inviteeId, String message) {
        return Invitation.builder()
                .eventId(eventId)
                .inviteeId(inviteeId)
                .message(message)
                .build();
    }
}
