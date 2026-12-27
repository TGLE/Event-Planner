package com.tgle.planner.invitation.presentation.dto.request;

import com.tgle.planner.invitation.domain.criteria.InvitationFilter;
import com.tgle.planner.invitation.domain.criteria.InvitationSortOption;

public record InvitationGetRequest(
        InvitationFilter filter,
        InvitationSortOption sortOption
) {
}
