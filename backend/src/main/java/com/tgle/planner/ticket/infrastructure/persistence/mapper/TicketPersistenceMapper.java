package com.tgle.planner.ticket.infrastructure.persistence.mapper;

import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TicketPersistenceMapper {

    @Mapping(target = "event.id", source = "eventId")
    @Mapping(target = "user.id", source = "userId")
    @Mapping(target = "ticketType", source = "ticketTypeId")
    TicketEntity toJpaEntity(Ticket ticket);

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "ticketTypeId", source = "ticketType.id")
    Ticket toDomainEntity(TicketEntity ticketEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "event", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "ticketType", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateJpaEntity(Ticket ticket, @MappingTarget TicketEntity ticketEntity);

    List<TicketEntity> toJpaEntityList(List<Ticket> tickets);

    List<Ticket> toDomainEntityList(List<TicketEntity> ticketEntities);

    default TicketTypeEntity toTicketTypeReference(Long ticketTypeId) {
        return ticketTypeId == null ? null : TicketTypeEntity.builder().id(ticketTypeId).build();
    }
}
