package com.tgle.planner.user.presentation;

import com.tgle.planner.user.application.projections.PublicUserSummary;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.criteria.UserSearchCriteria;
import com.tgle.planner.user.presentation.dto.request.UserSearchRequest;
import com.tgle.planner.user.presentation.dto.response.PublicUserResponse;
import com.tgle.planner.user.presentation.dto.response.PublicUserSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {
    @Mapping(target = "displayName", source = "fullName")
    PublicUserResponse toResponse (User user);

    @Mapping(target = "displayName", source = "fullName")
    PublicUserSummaryResponse toResponse(PublicUserSummary summary);

    UserSearchCriteria toCriteria(UserSearchRequest request);
}
