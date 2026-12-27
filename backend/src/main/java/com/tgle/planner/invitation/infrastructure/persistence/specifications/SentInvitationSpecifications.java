package com.tgle.planner.invitation.infrastructure.persistence.specifications;

import com.tgle.planner.invitation.domain.criteria.InvitationFilter;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class SentInvitationSpecifications {
    private SentInvitationSpecifications() {}

    public static Specification<InvitationEntity> filter(Long eventId, InvitationFilter filter, Instant now) {
        return Specification
                .where(InvitationSpecifications.hasEvent(eventId))
                .and(InvitationSpecifications.matchesFilter(filter, now));
    }
}
