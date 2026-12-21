package com.tgle.planner.ticket.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

public class BaseTicketTypeControllerTest extends BaseControllerTest {

    @Autowired
    protected TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    protected TicketJpaRepository ticketJpaRepository;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    protected TicketTypeEntity ticketType;
    protected EventEntity event;
    protected UserEntity organizer;
    protected UserEntity user;

    @BeforeEach
    void setUp() {
        organizer = signIn(1L, "John", "Doe");
    }

    protected String ticketTypePath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + ApiPaths.TICKET_TYPES;
    }
}
