package com.tgle.planner.event.domain.model;

import com.tgle.planner.core.errorhandling.exception.*;
import com.tgle.planner.event.domain.EventValidator;
import com.tgle.planner.event.domain.data.EventCreateData;
import com.tgle.planner.event.domain.data.EventUpdateData;
import com.tgle.planner.event.domain.enums.*;
import com.tgle.planner.shared.domain.Capacity;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Event {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long publicId;
    private final String title;
    private final String location;
    private final String description;
    private final String imagePath;
    private final Instant startTime;
    private final Instant endTime;
    private final Capacity capacity;
    private final EventVisibility visibility;
    private final EventEntryType entryType;
    private final EventStatus status;
    private final EventState state;
    private final Long organizerId;
    private final EventDates dates;

    @Builder(toBuilder = true)
    private Event(Long id, Long publicId, String title, String location, String description, String imagePath,
                  Instant startTime, Instant endTime, Capacity capacity, EventVisibility visibility,
                  EventEntryType entryType, EventStatus status, EventState state, Long organizerId,
                  EventDates dates
    ) {
        EventValidator.validateTitle(title);
        EventValidator.validateLocation(location);
        EventValidator.validateDescription(description);
        EventValidator.validateImagePath(imagePath);
        EventValidator.validateTimeRange(startTime, endTime);
        EventValidator.validateOrganizerId(organizerId);
        EventValidator.validatePublicId(publicId);

        this.id = id;
        this.publicId = publicId;
        this.title = title;
        this.location = location;
        this.description = description;
        this.imagePath = imagePath;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity != null ? capacity : Capacity.unlimited();
        this.visibility = visibility != null ? visibility : EventVisibility.PRIVATE;
        this.entryType = entryType != null ? entryType : EventEntryType.FREE;
        this.status = status != null ? status : EventStatus.DRAFT;
        this.state = state != null ? state : EventState.ACTIVE;
        this.organizerId = organizerId;
        this.dates = dates != null ? dates : EventDates.none();
    }

    public static Event create(EventCreateData data, Long publicId, Long organizerId) {
        return Event.builder()
                .publicId(publicId)
                .title(data.title())
                .location(data.location())
                .description(data.description())
                .startTime(data.startTime())
                .endTime(data.endTime())
                .capacity(data.capacity())
                .visibility(data.visibility())
                .entryType(data.entryType())
                .organizerId(organizerId)
                .build();
    }

    public Event update(EventUpdateData data) {
        EventBuilder builder = toBuilder();
        if (data.title() != null) {
            builder.title(data.title());
        }
        data.location().ifPresent(builder::location);
        data.description().ifPresent(builder::description);
        data.startTime().ifPresent(builder::startTime);
        data.endTime().ifPresent(builder::endTime);
        data.capacity().ifPresent(builder::capacity);
        data.visibility().ifPresent(builder::visibility);
        data.entryType().ifPresent(builder::entryType);
        return builder.build();
    }

    public void ensureCanUpdate(EventUpdateData data, Instant now, Duration checkInLead) {
        if (isDeleted()) {
            throw new IllegalEventStateException("Cannot update an event that is deleted");
        }
        if (isFinished()) {
            throw new IllegalEventStateException("Cannot update an event that is finished");
        }
        if (isCancelled()) {
            ensureOnlyDescriptionChanges(data);
            return;
        }
        List<String> errors = isPublished()
                ? validatePublishedUpdateRestrictions(data, now, checkInLead)
                : validateDraftUpdateRestrictions(data, now);

        if (!errors.isEmpty()) {
            throw new InvalidEventException(errors);
        }
    }

    public Event publish(Instant now) {
        if (isDeleted()) {
            throw new IllegalEventStateException("Cannot publish an event that is deleted");
        }
        if (isPublished()) {
            throw new IllegalEventStateException("The event is already published");
        }
        if (!isDraft()) {
            throw new IllegalEventStateException("Only draft events can be published");
        }
        List<String> errors = validatePublishRequirements(now);
        if (!errors.isEmpty()) {
            throw new InvalidEventException(errors);
        }
        return toBuilder()
                .status(EventStatus.PUBLISHED)
                .dates(dates.publish(now))
                .build();
    }

    public Event cancel(Instant now) {
        if (isDeleted()) {
            throw new IllegalEventStateException("Cannot cancel an event that is deleted");
        }
        if (isCancelled()) {
            throw new IllegalEventStateException("The event is already cancelled");
        }
        if (!isPublished()) {
            throw new IllegalEventStateException("Only published events can be cancelled");
        }
        return toBuilder()
                .status(EventStatus.CANCELLED)
                .dates(dates.cancel(now))
                .build();
    }

    public Event restore() {
        if (!isDeleted()) {
            throw new IllegalEventStateException("Only deleted events can be restored");
        }
        return toBuilder()
                .state(EventState.ACTIVE)
                .dates(dates.restore())
                .build();
    }

    public Event delete(Instant now) {
        if (isDeleted()) {
            throw new IllegalEventStateException("The event is already deleted");
        }
        return toBuilder()
                .state(EventState.DELETED)
                .dates(dates.delete(now))
                .build();
    }

    public Event updateImage(String imagePath) {
        return this.toBuilder()
                .imagePath(imagePath)
                .build();
    }

    public Event deleteImage() {
        return this.toBuilder()
                .imagePath(null)
                .build();
    }

    public Set<EventChange> changesFrom(Event last) {
        Set<EventChange> changes = EnumSet.noneOf(EventChange.class);
        if (!Objects.equals(title, last.title)) {
            changes.add(EventChange.TITLE);
        }
        if (!Objects.equals(location, last.location)) {
            changes.add(EventChange.LOCATION);
        }
        if (!Objects.equals(description, last.description)) {
            changes.add(EventChange.DESCRIPTION);
        }
        if (!Objects.equals(startTime, last.startTime)) {
            changes.add(EventChange.START_TIME);
        }
        if (!Objects.equals(endTime, last.endTime)) {
            changes.add(EventChange.END_TIME);
        }
        return changes;
    }

    public void ensureViewableBy(EventRole role) {
        if (role != EventRole.ORGANIZER && !isViewableBy(role)) {
            throw new EventNotViewableException("Event is not viewable");
        }
    }

    public void ensureCanViewParticipants(EventRole role) {
        ensureViewableBy(role);
        if (role == EventRole.VISITOR) {
            throw new EventAccessDeniedException("Only the organizer and participants can view participants");
        }
    }

    public void ensureModifiableBy(EventRole role) {
        if (role == EventRole.ORGANIZER) {
            return;
        }
        if (!isViewableBy(role)) {
            throw new EventNotViewableException("Event is not viewable");
        }
        throw new EventAccessDeniedException("Invalid organizer cannot access this resource");
    }

    public void ensureCanUpdateImage() {
        if (isDeleted()) {
            throw new IllegalEventStateException("Cannot update the image of an event that is deleted");
        }
        if (isFinished() || isCancelled()) {
            throw new IllegalEventStateException(
                    "Cannot update the image of an event that is " + status.name().toLowerCase()
            );
        }
    }

    public void ensureCanBeJoinedBy(Long userId, long joinedCount, Instant now) {
        if (isOrganizer(userId)) {
            throw new ConflictException("The organizer cannot create their own event");
        }
        ensureAcceptsParticipants(now);
        ensureHasSpace(joinedCount);
    }

    public Instant invitationExpiry(Instant now, Duration ttl) {
        Instant byTtl = now.plus(ttl);
        return startTime.isBefore(byTtl) ? startTime : byTtl;
    }

    public void ensureAcceptsParticipants(Instant now) {
        if (!isPublished() || !isActive()) {
            throw new IllegalEventStateException("Only published events can be joined");
        }
        if (!endTime.isAfter(now)) {
            throw new IllegalEventStateException("The event has already ended");
        }
    }

    public void ensureCanManageTicketTypes() {
        ensureNotDeleted();
        if (isFinished() || isCancelled()) {
            throw new IllegalEventStateException(
                    "Cannot change ticket types of an event that is " + status.name().toLowerCase()
            );
        }
        if (!isTicketRequired()) {
            throw new IllegalEventStateException("Ticket types are only available for events that require tickets");
        }
    }

    public void ensureCheckInOpen(Instant now, Duration lead) {
        if (!isPublished() || !isActive()) {
            throw new IllegalEventStateException("Check-in is only available for published events");
        }
        if (now.isBefore(startTime.minus(lead))) {
            throw new IllegalEventStateException("Check-in has not opened yet");
        }
        if (!endTime.isAfter(now)) {
            throw new IllegalEventStateException("Check-in has closed");
        }
    }

    public void ensureNotDeleted() {
        if (isDeleted()) {
            throw new IllegalEventStateException("The event is deleted");
        }
    }

    public boolean isPurgeable(Instant cutoff) {
        return isDeleted() && dates.getDeletedAt() != null && !dates.getDeletedAt().isAfter(cutoff);
    }

    public boolean isOrganizer(Long userId) {
        return userId != null && userId.equals(organizerId);
    }

    public boolean isPubliclyVisible() {
        return isActive() && isPublic() && !isDraft();
    }

    public boolean isPublic() {
        return visibility == EventVisibility.PUBLIC;
    }

    public boolean isPrivate() {
        return visibility == EventVisibility.PRIVATE;
    }

    public boolean isDraft() {
        return status == EventStatus.DRAFT;
    }

    public boolean isPublished() {
        return status == EventStatus.PUBLISHED;
    }

    public boolean isFinished() {
        return status == EventStatus.FINISHED;
    }

    public boolean isCancelled() {
        return status == EventStatus.CANCELLED;
    }

    public boolean isActive() {
        return state == EventState.ACTIVE;
    }

    public boolean isDeleted() {
        return state == EventState.DELETED;
    }

    public boolean isTicketRequired() {
        return entryType == EventEntryType.TICKET_REQUIRED;
    }

    public boolean isFree() {
        return entryType == EventEntryType.FREE;
    }

    private boolean isViewableBy(EventRole role) {
        return isPubliclyVisible() || (role == EventRole.PARTICIPANT && isActive() && !isDraft());
    }

    private boolean hasSpaceFor(long joinedCount) {
        return capacity.isUnlimited() || joinedCount < capacity.value();
    }

    private boolean hasChangesOtherThanDescription(EventUpdateData data) {
        return data.title() != null || data.location().isPresent() || data.startTime().isPresent()
                || data.endTime().isPresent() || data.capacity().isPresent()
                || data.visibility().isPresent() || data.entryType().isPresent();
    }

    private void ensureHasSpace(long joinedCount) {
        if (!hasSpaceFor(joinedCount)) {
            throw new ConflictException("The event is full");
        }
    }

    private void ensureOnlyDescriptionChanges(EventUpdateData data) {
        if (hasChangesOtherThanDescription(data)) {
            throw new IllegalEventStateException("Only the description can be changed for cancelled events");
        }
    }

    private List<String> validateDraftUpdateRestrictions(EventUpdateData data, Instant now) {
        List<String> errors = new ArrayList<>();
        if (data.startTime().isPresent()) {
            EventValidator.checkNotFutureStartTime(data.startTime().orElse(null), now)
                    .ifPresent(errors::add);
        }
        return errors;
    }

    private List<String> validatePublishedUpdateRestrictions(EventUpdateData data, Instant now, Duration checkInLead) {
        List<String> errors = new ArrayList<>();
        if (data.location().isPresent() && data.location().orElse(null) == null) {
            errors.add("Location cannot be cleared for a published event");
        }
        if (data.startTime().isPresent()) {
            EventValidator.checkPublishedStartTimeChange(startTime, data.startTime().orElse(null), now, checkInLead)
                    .ifPresent(errors::add);
        }
        if (data.endTime().isPresent()) {
            EventValidator.checkPublishedEndTimeChange(endTime, data.endTime().orElse(null), now)
                    .ifPresent(errors::add);
        }
        if (data.entryType().isPresent()) {
            EventValidator.checkPublishedEntryTypeChange(entryType, data.entryType().orElse(null))
                    .ifPresent(errors::add);
        }
        return errors;
    }

    private List<String> validatePublishRequirements(Instant now) {
        List<String> errors = new ArrayList<>();
        if (title == null) {
            errors.add("Title is required");
        }
        if (location == null) {
            errors.add("Location is required");
        }
        if (startTime == null) {
            errors.add("Start time is required");
        } else if (!startTime.isAfter(now)) {
            errors.add("Start time must be in the future");
        }
        if (endTime == null) {
            errors.add("End time is required");
        }
        if (visibility == null) {
            errors.add("Visibility is required");
        }
        if (entryType == null) {
            errors.add("Entry type is required");
        }
        return errors;
    }
}
