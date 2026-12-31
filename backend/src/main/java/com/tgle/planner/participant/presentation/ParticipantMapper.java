package com.tgle.planner.participant.presentation;

import com.tgle.planner.participant.application.ParticipationSummaryWithBookmark;
import com.tgle.planner.participant.application.dto.result.ParticipantResult;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.domain.criteria.ParticipationSearchCriteria;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.presentation.dto.request.ParticipationSearchRequest;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
import com.tgle.planner.participant.presentation.dto.response.ParticipantSummaryResponse;
import com.tgle.planner.participant.presentation.dto.response.ParticipationSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ParticipantMapper {
    ParticipantResult toResult(Participant participant, Long eventPublicId);
    ParticipantResponse toResponse(ParticipantResult result);
    ParticipantSummaryResponse toResponse(ParticipantSummary summary);
    ParticipationSearchCriteria toCriteria(ParticipationSearchRequest request);

    @Mapping(target = ".", source = "summary")
    @Mapping(target = "imageUrl", source = "summary.imagePath")
    @Mapping(target = "viewerRole", constant = "PARTICIPANT")
    ParticipationSummaryResponse toResponse(ParticipationSummaryWithBookmark summary);
}
