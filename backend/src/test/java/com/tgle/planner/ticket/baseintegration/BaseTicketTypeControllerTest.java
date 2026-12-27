package com.tgle.planner.ticket.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseTicketTypeControllerTest extends BaseEventControllerTest {

    @Autowired
    protected TicketTypeJpaRepository ticketTypeJpaRepository;

    protected TicketTypeEntity ticketType;

    protected String ticketTypePath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + ApiPaths.TICKET_TYPES;
    }
}
