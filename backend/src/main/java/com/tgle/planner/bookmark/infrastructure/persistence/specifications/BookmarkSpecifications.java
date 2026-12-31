package com.tgle.planner.bookmark.infrastructure.persistence.specifications;

import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.event.domain.criteria.EventSortOption;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.specifications.EventSpecifications;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

public final class BookmarkSpecifications {

    private BookmarkSpecifications() {}

    public static Specification<BookmarkEntity> filter(Long userId, PublicEventSearchCriteria criteria) {
        return Specification.where(hasUser(userId))
                .and(matchesViewableEvent(userId, criteria));
    }

    public static Specification<BookmarkEntity> hasUser(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<BookmarkEntity> matchesViewableEvent(Long userId, PublicEventSearchCriteria criteria) {
        Specification<EventEntity> eventSpecification = Specification.where(isViewableBy(userId))
                .and(EventSpecifications.matchesSearch(criteria.search()))
                .and(EventSpecifications.matchesLocation(criteria.location()))
                .and(EventSpecifications.startsAfter(criteria.startsAfter()))
                .and(EventSpecifications.startsBefore(criteria.startsBefore()))
                .and(EventSpecifications.minCapacity(criteria.minCapacity()))
                .and(EventSpecifications.maxCapacity(criteria.maxCapacity()))
                .and(EventSpecifications.hasEntryType(criteria.entryType()));

        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<EventEntity> event = subquery.from(EventEntity.class);
            subquery.select(cb.literal(1L))
                    .where(cb.equal(event, root.get("event")),
                            eventSpecification.toPredicate(event, query, cb));
            return cb.exists(subquery);
        };
    }

    public static Specification<EventEntity> isViewableBy(Long userId) {
        return Specification.where(EventSpecifications.notDeleted())
                .and(isAccessibleTo(userId));
    }

    private static Specification<EventEntity> isAccessibleTo(Long userId) {
        return (root, query, cb) -> {
            Predicate isOrganizer = cb.equal(root.get("organizer").get("id"), userId);
            Predicate isNotDraft = cb.notEqual(root.get("status"), EventStatus.DRAFT);
            Predicate isPubliclyNotDraft = cb.and(cb.equal(root.get("visibility"), EventVisibility.PUBLIC), isNotDraft);

            Subquery<Long> participantSubquery = query.subquery(Long.class);
            Root<ParticipantEntity> participant = participantSubquery.from(ParticipantEntity.class);
            participantSubquery.select(cb.literal(1L))
                    .where(
                            cb.equal(participant.get("event"), root),
                            cb.equal(participant.get("user").get("id"), userId),
                            cb.equal(participant.get("status"), ParticipantStatus.JOINED)
                    );

            Predicate isJoinedParticipant = cb.and(isNotDraft, cb.exists(participantSubquery));
            return cb.or(isOrganizer, isPubliclyNotDraft, isJoinedParticipant);
        };
    }
}
