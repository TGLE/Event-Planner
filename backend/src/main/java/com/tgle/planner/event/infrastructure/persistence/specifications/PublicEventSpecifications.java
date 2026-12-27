package com.tgle.planner.event.infrastructure.persistence.specifications;

import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import org.springframework.data.jpa.domain.Specification;

public final class PublicEventSpecifications {
    private PublicEventSpecifications() {}

    public static Specification<EventEntity> filter(PublicEventSearchCriteria criteria) {
        return Specification.where(isPubliclyVisible())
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
        return Specification.where(EventSpecifications.hasVisibility(EventVisibility.PUBLIC))
                .and(EventSpecifications.hasStatus(EventStatus.PUBLISHED))
                .and(EventSpecifications.notDeleted());
    }
}
