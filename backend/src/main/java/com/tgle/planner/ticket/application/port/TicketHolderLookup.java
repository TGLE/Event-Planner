package com.tgle.planner.ticket.application.port;

import com.tgle.planner.ticket.application.TicketHolder;

public interface TicketHolderLookup {
    TicketHolder findById(Long userId);
}
