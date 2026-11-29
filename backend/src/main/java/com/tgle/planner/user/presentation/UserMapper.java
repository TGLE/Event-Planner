package com.tgle.planner.user.presentation;

import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.infrastructure.projections.PublicUserSummary;
import com.tgle.planner.user.presentation.dto.request.UserSearchRequest;
import com.tgle.planner.user.presentation.dto.response.PublicUserResponse;
import com.tgle.planner.user.presentation.dto.response.PublicUserSummaryResponse;
import com.tgle.planner.user.presentation.search.UserSearchCriteria;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {
    @Mapping(source = "fullName", target = "displayName")
    PublicUserResponse toResponse (User user);

    @Mapping(source = "fullName", target = "displayName")
    PublicUserSummaryResponse toResponse(PublicUserSummary summary);

    UserSearchCriteria toCriteria(UserSearchRequest request);
}
