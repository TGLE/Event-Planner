package com.tgle.planner.participant.infrastructure.persistence;

import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public final class ParticipationSpecifications {

    private static final Set<EventStatus> LISTED_STATUSES = Collections.unmodifiableSet(
            EnumSet.of(EventStatus.PUBLISHED, EventStatus.FINISHED, EventStatus.CANCELLED));

    private ParticipationSpecifications() {}

    public static Specification<ParticipantEntity> filter(Long userId) {
        return Specification.where(hasUser(userId))
                .and(notOrganizedBy(userId))
                .and(isJoined())
                .and(eventNotDeleted())
                .and(eventHasListedStatus());
    }

    public static Specification<ParticipantEntity> hasUser(Long userId) {
        return (root, query, cb) ->
                cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<ParticipantEntity> notOrganizedBy(Long userId) {
        return (root, query, cb) ->
                cb.notEqual(root.get("event").get("organizer").get("id"), userId);
    }

    public static Specification<ParticipantEntity> isJoined() {
        return (root, query, cb) ->
                cb.equal(root.get("status"), ParticipantStatus.JOINED);
    }

    public static Specification<ParticipantEntity> eventNotDeleted() {
        return (root, query, cb) ->
                cb.notEqual(root.get("event").get("state"), EventState.DELETED);
    }

    public static Specification<ParticipantEntity> eventHasListedStatus() {
        return (root, query, cb) ->
                root.get("event").get("status").in(LISTED_STATUSES);
    }
}
