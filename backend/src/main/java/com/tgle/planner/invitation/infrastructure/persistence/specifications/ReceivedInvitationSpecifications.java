package com.tgle.planner.invitation.infrastructure.persistence.specifications;

import com.tgle.planner.invitation.domain.criteria.InvitationFilter;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class ReceivedInvitationSpecifications {
    private ReceivedInvitationSpecifications() {}

    public static Specification<InvitationEntity> filter(Long inviteeId, InvitationFilter filter, Instant now) {
        InvitationFilter finalFilter = (filter == null) ? InvitationFilter.PENDING : filter;

        return Specification
                .where(InvitationSpecifications.hasInvitee(inviteeId))
                .and(InvitationSpecifications.eventNotDeleted())
                .and(InvitationSpecifications.matchesFilter(finalFilter, now));
    }
}
