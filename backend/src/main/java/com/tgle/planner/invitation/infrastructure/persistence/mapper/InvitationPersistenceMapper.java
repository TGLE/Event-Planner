package com.tgle.planner.invitation.infrastructure.persistence.mapper;

import com.tgle.planner.event.application.CapacityMapper;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = CapacityMapper.class)
public interface InvitationPersistenceMapper {

    @Mapping(target = "event.id", source = "eventId")
    @Mapping(target = "invitee.id", source = "inviteeId")
    InvitationEntity toJpaEntity(Invitation invitation);

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "inviteeId", source = "invitee.id")
    Invitation toDomainEntity(InvitationEntity invitationEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "event", ignore = true)
    @Mapping(target = "invitee", ignore = true)
    void updateJpaEntity(Invitation invitation, @MappingTarget InvitationEntity invitationEntity);

    List<InvitationEntity> toJpaEntityList(List<Invitation> invitations);

    List<Invitation> toDomainEntityList(List<InvitationEntity> invitationEntities);
}
