package com.tgle.planner.event.infrastructure.persistence.specifications;

import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.domain.search.PublicEventSearchCriteria;
import org.springframework.data.jpa.domain.Specification;

public final class PublicEventSpecifications {
    private PublicEventSpecifications() {}

    public static Specification<EventEntity> filter(PublicEventSearchCriteria criteria) {
        Specification<EventEntity> defaultSpec = Specification.where(isPubliclyVisible());

        return criteria == null
                ? defaultSpec
                : defaultSpec
                .and(EventSpecifications.matchesSearch(criteria.search()))
                .and(EventSpecifications.matchesLocation(criteria.location()))
                .and(EventSpecifications.startsAfter(criteria.startsAfter()))
                .and(EventSpecifications.startsBefore(criteria.startsBefore()))
                .and(EventSpecifications.minCapacity(criteria.minCapacity()))
                .and(EventSpecifications.maxCapacity(criteria.maxCapacity()))
                .and(EventSpecifications.hasEntryType(criteria.entryType()));
    }

    public static Specification<EventEntity> filter(Long organizerId, PublicEventSearchCriteria criteria) {
        return filter(criteria)
                .and(EventSpecifications.hasOrganizer(organizerId));
    }

    public static Specification<EventEntity> isPubliclyVisible() {
        return ((root, query, cb) -> cb.and(
                cb.equal(root.get("visibility"), EventVisibility.PUBLIC),
                cb.equal(root.get("status"), EventStatus.PUBLISHED),
                cb.equal(root.get("state"), EventState.ACTIVE)));
    }
}
