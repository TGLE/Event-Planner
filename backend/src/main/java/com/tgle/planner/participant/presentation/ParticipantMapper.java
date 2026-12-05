package com.tgle.planner.participant.presentation;

import com.tgle.planner.participant.application.dto.result.ParticipantResult;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipantSummary;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
import com.tgle.planner.participant.presentation.dto.response.ParticipantSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ParticipantMapper {
    ParticipantResponse toResponse(ParticipantResult result);
    ParticipantResult toResult(Participant participant, Long eventPublicId);
    ParticipantSummaryResponse toResponse(ParticipantSummary summary);
}
