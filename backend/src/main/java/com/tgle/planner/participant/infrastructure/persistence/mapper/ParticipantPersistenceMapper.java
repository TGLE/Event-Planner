package com.tgle.planner.participant.infrastructure.persistence.mapper;

import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipantSummaryView;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipationSummaryView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ParticipantPersistenceMapper {

    @Mapping(target = "event.id", source = "eventId")
    @Mapping(target = "user.id", source = "userId")
    ParticipantEntity toJpaEntity(Participant participant);

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "userId", source = "user.id")
    Participant toDomainEntity(ParticipantEntity participantEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "event", ignore = true)
    @Mapping(target = "user", ignore = true)
    void updateJpaEntity(Participant participant, @MappingTarget ParticipantEntity participantEntity);

    @Mapping(target = "firstName", source = "userFirstName")
    @Mapping(target = "lastName", source = "userLastName")
    @Mapping(target = "joinedAt", source = "createdAt")
    ParticipantSummary toSummary(ParticipantSummaryView view);

    @Mapping(target = "title", source = "eventTitle")
    @Mapping(target = "location", source = "eventLocation")
    @Mapping(target = "imagePath", source = "eventImagePath")
    @Mapping(target = "startTime", source = "eventStartTime")
    @Mapping(target = "endTime", source = "eventEndTime")
    @Mapping(target = "entryType", source = "eventEntryType")
    @Mapping(target = "status", source = "eventStatus")
    @Mapping(target = "joinedAt", source = "createdAt")
    ParticipationSummary toSummary(ParticipationSummaryView view);

    List<ParticipantEntity> toJpaEntityList(List<Participant> participants);

    List<Participant> toDomainEntityList(List<ParticipantEntity> participantEntities);
}
