package com.tgle.planner.invitation.presentation;

import com.tgle.planner.invitation.application.dto.command.InviteCommand;
import com.tgle.planner.invitation.application.dto.result.InvitationBatchResult;
import com.tgle.planner.invitation.application.dto.result.InvitationResult;
import com.tgle.planner.invitation.application.dto.result.InviteeResult;
import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.domain.criteria.InvitationFilterCriteria;
import com.tgle.planner.invitation.presentation.dto.request.InvitationGetRequest;
import com.tgle.planner.invitation.presentation.dto.request.InviteRequest;
import com.tgle.planner.invitation.presentation.dto.response.InvitationBatchResponse;
import com.tgle.planner.invitation.presentation.dto.response.InvitationResponse;
import com.tgle.planner.invitation.presentation.dto.response.ReceivedInvitationSummaryResponse;
import com.tgle.planner.invitation.presentation.dto.response.SentInvitationSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface InvitationMapper {
    InviteCommand toCommand(InviteRequest request, Long eventPublicId, Long userId);
    InvitationBatchResponse toResponse(InvitationBatchResult result);
    InvitationBatchResponse.InviteeResponse toResponse(InviteeResult result);
    InvitationResponse toResponse(InvitationResult result);
    InvitationFilterCriteria toCriteria(InvitationGetRequest request);

    @Mapping(target = "status", source = "invitationStatus")
    @Mapping(target = "event.publicId", source = "eventPublicId")
    @Mapping(target = "event.title", source = "eventTitle")
    @Mapping(target = "event.location", source = "eventLocation")
    @Mapping(target = "event.startTime", source = "eventStartTime")
    @Mapping(target = "event.endTime", source = "eventEndTime")
    @Mapping(target = "event.status", source = "eventStatus")
    @Mapping(target = "organizer.publicId", source = "organizerPublicId")
    @Mapping(target = "organizer.firstName", source = "organizerFirstName")
    @Mapping(target = "organizer.lastName", source = "organizerLastName")
    ReceivedInvitationSummaryResponse toResponse(ReceivedInvitationSummary summary);
    SentInvitationSummaryResponse toResponse(SentInvitationSummary summary);
}
