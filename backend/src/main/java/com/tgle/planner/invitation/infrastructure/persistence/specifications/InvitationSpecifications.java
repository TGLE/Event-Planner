package com.tgle.planner.invitation.infrastructure.persistence.specifications;

import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.domain.search.InvitationFilter;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class InvitationSpecifications {
    private InvitationSpecifications() {}

    public static Specification<InvitationEntity> hasInvitee(Long inviteeId) {
        return ((root, query, cb) ->
                cb.equal(root.get("invitee").get("id"), inviteeId));
    }

    public static Specification<InvitationEntity> hasEvent(Long eventId) {
        return ((root, query, cb) ->
                cb.equal(root.get("event").get("id"), eventId));
    }

    public static Specification<InvitationEntity> eventNotDeleted() {
        return ((root, query, cb) ->
                cb.notEqual(root.get("event").get("state"), EventState.DELETED));
    }

    public static Specification<InvitationEntity> hasStatus(InvitationStatus status) {
        return ((root, query, cb) ->
                status == null ? null : cb.equal(root.get("status"), status));
    }

    public static Specification<InvitationEntity> expiresAfter(Instant now) {
        return ((root, query, cb) ->
                now == null ? null : cb.greaterThan(root.get("expiresAt"), now));
    }

    public static Specification<InvitationEntity> expiresAtOrBefore(Instant now) {
        return ((root, query, cb) ->
                now == null ? null : cb.lessThanOrEqualTo(root.get("expiresAt"), now));
    }

    public static Specification<InvitationEntity> matchesFilter(InvitationFilter filter, Instant now) {
        if (filter == null) {
            return Specification.unrestricted();
        }

        return switch (filter) {
            case PENDING -> hasStatus(InvitationStatus.PENDING).and(expiresAfter(now));
            case EXPIRED -> hasStatus(InvitationStatus.PENDING).and(expiresAtOrBefore(now));
            case ACCEPTED -> hasStatus(InvitationStatus.ACCEPTED);
            case DECLINED -> hasStatus(InvitationStatus.DECLINED);
        };
    }
}
