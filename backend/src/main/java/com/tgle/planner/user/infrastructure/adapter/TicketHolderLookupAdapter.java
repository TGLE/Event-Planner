package com.tgle.planner.user.infrastructure.adapter;

import com.tgle.planner.ticket.application.TicketHolder;
import com.tgle.planner.ticket.application.port.TicketHolderLookup;
import com.tgle.planner.user.application.projections.UserName;
import com.tgle.planner.user.application.service.UserLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TicketHolderLookupAdapter implements TicketHolderLookup {

    private final UserLookupService userLookupService;

    @Override
    public TicketHolder findById(Long userId) {
        UserName userName = userLookupService.findNameById(userId);
        return new TicketHolder(userName.firstName(), userName.lastName());
    }
}
