package com.tgle.planner.notification.infrastructure.adapter;

import com.tgle.planner.invitation.application.service.InvitationLookupService;
import com.tgle.planner.notification.application.port.EventInvitationLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class InvitationLookupAdapter implements EventInvitationLookup {

    private final InvitationLookupService invitationLookupService;
    private final Clock clock;

    @Override
    public Set<Long> findPendingInviteeIds(Long eventId) {
        return invitationLookupService.findPendingInviteeIds(eventId, Instant.now(clock));
    }
}
