package com.tgle.planner.bookmark.infrastructure.persistence.mapper;

import com.tgle.planner.bookmark.domain.model.Bookmark;
import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.bookmark.infrastructure.persistence.projections.BookmarkedEventSummaryView;
import com.tgle.planner.event.application.projections.PublicEventSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface BookmarkPersistenceMapper {

    @Mapping(target = "user.id", source = "userId")
    @Mapping(target = "event.id", source = "eventId")
    BookmarkEntity toJpaEntity(Bookmark bookmark);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "eventId", source = "event.id")
    Bookmark toDomainEntity(BookmarkEntity bookmarkEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "event", ignore = true)
    void updateJpaEntity(Bookmark bookmark, @MappingTarget BookmarkEntity bookmarkEntity);

    @Mapping(target = "id", source = "eventId")
    @Mapping(target = "publicId", source = "eventPublicId")
    @Mapping(target = "organizerId", source = "eventOrganizerId")
    @Mapping(target = "title", source = "eventTitle")
    @Mapping(target = "location", source = "eventLocation")
    @Mapping(target = "imagePath", source = "eventImagePath")
    @Mapping(target = "startTime", source = "eventStartTime")
    @Mapping(target = "endTime", source = "eventEndTime")
    @Mapping(target = "entryType", source = "eventEntryType")
    @Mapping(target = "publishedAt", source = "eventDatesPublishedAt")
    PublicEventSummary toSummary(BookmarkedEventSummaryView view);

    List<BookmarkEntity> toJpaEntityList(List<Bookmark> bookmarks);

    List<Bookmark> toDomainEntityList(List<BookmarkEntity> bookmarkEntities);
}
