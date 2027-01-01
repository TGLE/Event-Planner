package com.tgle.planner.invitation.infrastructure.adapter;

import com.tgle.planner.event.application.port.EventDataPurger;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InvitationPurgeAdapter implements EventDataPurger {

    private final InvitationJpaRepository invitationJpaRepository;

    @Override
    public void purgeByEventId(Long eventId) {
        invitationJpaRepository.deleteByEventId(eventId);
    }
}
