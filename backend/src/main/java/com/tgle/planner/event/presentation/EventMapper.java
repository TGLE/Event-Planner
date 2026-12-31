package com.tgle.planner.event.presentation;

import com.tgle.planner.event.application.CapacityMapper;
import com.tgle.planner.event.application.EventSummaryWithBookmark;
import com.tgle.planner.event.application.PublicEventSummaryWithRole;
import com.tgle.planner.event.application.dto.command.EventCreateCommand;
import com.tgle.planner.event.application.dto.command.EventImageUploadCommand;
import com.tgle.planner.event.application.dto.command.EventUpdateCommand;
import com.tgle.planner.event.application.dto.result.EventResult;
import com.tgle.planner.event.application.projections.EventSummary;
import com.tgle.planner.event.domain.criteria.EventSearchCriteria;
import com.tgle.planner.event.domain.criteria.PublicEventSearchCriteria;
import com.tgle.planner.event.domain.data.EventCreateData;
import com.tgle.planner.event.domain.data.EventUpdateData;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.event.presentation.dto.request.*;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.event.presentation.dto.response.EventSummaryResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = CapacityMapper.class)
public interface EventMapper {
    EventCreateCommand toCommand(EventCreateRequest request, Long userId);
    EventCreateData toData(EventCreateCommand command);

    EventUpdateCommand toCommand(EventUpdateRequest request, Long publicId, Long userId);
    EventUpdateData toData(EventUpdateCommand command);

    EventImageUploadCommand toCommand(EventImageUploadRequest request, Long publicId, Long userId);

    EventSearchCriteria toCriteria(EventSearchRequest request);

    @Mapping(target = ".", source = "summary")
    @Mapping(target = "imageUrl", source = "summary.imagePath")
    EventSummaryResponse toResponse(EventSummaryWithBookmark summary);

    PublicEventSearchCriteria toCriteria(PublicEventSearchRequest request);

    @Mapping(target = ".", source = "summary")
    @Mapping(target = "imageUrl", source = "summary.imagePath")
    @Mapping(target = "viewerRole", source = "role")
    PublicEventSummaryResponse toResponse(PublicEventSummaryWithRole summary);

    @Mapping(target = "viewerRole", source = "role")
    @Mapping(target = "imageUrl", source = "event.imagePath")
    EventResponse toResponse(Event event, EventRole role, boolean bookmarked);

    @Mapping(target = "viewerRole", source = "role")
    @Mapping(target = "imageUrl", source = "event.imagePath")
    PublicEventResponse toPublicResponse(Event event, EventRole role, boolean bookmarked);

    @Mapping(target = "imageUrl", source = "imagePath")
    @Mapping(target = "bookmarked", constant = "false")
    EventResponse toResponse(EventResult result);
    EventResult toResult(Event event);
}
