package com.tgle.planner.invitation.presentation.dto.request;

import com.tgle.planner.invitation.domain.search.InvitationFilter;
import com.tgle.planner.invitation.domain.search.InvitationSortOption;

public record InvitationGetRequest(
        InvitationFilter filter,
        InvitationSortOption sortOption
) {
}
