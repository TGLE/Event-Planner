package com.tgle.planner.participant.infrastructure.persistence.mapper;

import com.tgle.planner.participant.domain.model.Participant;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipantSummaryView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ParticipantPersistenceMapper {

    @Mapping(target = "event.id", source = "eventId")
    @Mapping(target = "user.id", source = "userId")
    @Mapping(target = "ticketType", ignore = true)
    ParticipantEntity toJpaEntity(Participant participant);

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "ticketTypeId", source = "ticketType.id")
    Participant toDomainEntity(ParticipantEntity participantEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "event", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "ticketType", ignore = true)
    void updateJpaEntity(Participant participant,
                         @MappingTarget ParticipantEntity participantEntity);

    @Mapping(target = "firstName", source = "userFirstName")
    @Mapping(target = "lastName", source = "userLastName")
    @Mapping(target = "joinedAt", source = "createdAt")
    ParticipantSummary toSummary(ParticipantSummaryView participantSummaryView);

    List<ParticipantEntity> toJpaEntityList(List<Participant> participants);

    List<Participant> toDomainEntityList(List<ParticipantEntity> participantEntities);
}
