package com.tgle.planner.ticket.infrastructure.persistence.specifications;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.domain.search.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import org.springframework.data.jpa.domain.Specification;

public final class TicketTypeSpecifications {

    private TicketTypeSpecifications() {}

    public static Specification<TicketTypeEntity> filter(Long eventId, TicketTypeSearchCriteria criteria) {
        Specification<TicketTypeEntity> specification = hasEvent(eventId);
        return criteria == null ? specification : specification.and(hasStatus(criteria.status()));
    }

    public static Specification<TicketTypeEntity> hasEvent(Long eventId) {
        return (root, query, cb) -> cb.equal(root.get("event").get("id"), eventId);
    }

    public static Specification<TicketTypeEntity> hasStatus(TicketTypeStatus status) {
        return ((root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status));
    }
}
