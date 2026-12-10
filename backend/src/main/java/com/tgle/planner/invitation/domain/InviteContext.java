package com.tgle.planner.invitation.domain;

import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.user.application.projections.UserIdentity;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

public record InviteContext(
        Event event,
        Set<Long> requestPublicIds,
        Map<Long, UserIdentity> usersByPublicId,
        Set<Long> joinedUserIds,
        Map<Long, Invitation> invitationsByInviteeId,
        Instant now
) {
}
