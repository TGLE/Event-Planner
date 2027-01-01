package com.tgle.planner.event.application.service;

import com.tgle.planner.core.errorhandling.exception.ImageProcessingException;
import com.tgle.planner.core.properties.CheckInProperties;
import com.tgle.planner.event.application.event.*;
import com.tgle.planner.event.application.port.EventDataPurger;
import com.tgle.planner.event.application.port.PaidTicketChecker;
import com.tgle.planner.event.application.port.ParticipantCounter;
import com.tgle.planner.event.application.port.TicketTypeChecker;
import com.tgle.planner.event.domain.EventValidator;
import com.tgle.planner.event.domain.SnowflakeIdGenerator;
import com.tgle.planner.event.domain.data.EventCreateData;
import com.tgle.planner.event.domain.data.EventUpdateData;
import com.tgle.planner.event.domain.enums.EventChange;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.event.domain.repository.EventRepository;
import com.tgle.planner.image.application.ImageService;
import com.tgle.planner.image.application.ImageValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EventManagementService {

    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ParticipantCounter participantCounter;
    private final TicketTypeChecker ticketTypeChecker;
    private final CheckInProperties properties;
    private final ImageService imageService;
    private final ImageValidator imageValidator;
    private final EventRepository eventRepository;
    private final ApplicationEventPublisher eventPublisher;

    private final PaidTicketChecker paidTicketChecker;
    private final List<EventDataPurger> dataPurgers;

    @Transactional
    public Event createEvent(EventCreateData data, Long organizerId, Instant now) {
        Long publicId = snowflakeIdGenerator.nextId();
        EventValidator.validateFutureStartTime(data.startTime(), now);
        Event event = Event.create(data, publicId, organizerId);
        return eventRepository.save(event);
    }

    @Transactional
    public Event updateEvent(Event event, EventUpdateData data, Instant now) {
        event.ensureCanUpdate(data, now, properties.lead());
        validateEntryTypeChange(event, data);
        validatePublishedEventCapacity(event, data);
        Event updatedEvent = event.update(data);
        Event saved = eventRepository.save(updatedEvent);
        Set<EventChange> changes = updatedEvent.changesFrom(event);
        if (!saved.isDraft() && !changes.isEmpty()) {
            eventPublisher.publishEvent(new EventUpdatedEvent(
                    saved.getId(), saved.getPublicId(), saved.getTitle(),
                    saved.getStartTime(), saved.getEndTime(), changes));
        }
        return saved;
    }

    @Transactional
    public Event publishEvent(Event event, Instant now) {
        Event publishedEvent = event.publish(now);
        return eventRepository.save(publishedEvent);
    }

    @Transactional
    public Event cancelEvent(Event event, Instant now) {
        Event cancelledEvent = event.cancel(now);
        Event saved = eventRepository.save(cancelledEvent);
        eventPublisher.publishEvent(new EventCancelledEvent(saved.getId(), saved.getPublicId(), saved.getTitle()));
        return saved;
    }

    @Transactional
    public Event restoreEvent(Event event) {
        Event restoredEvent = event.restore();
        Event saved = eventRepository.save(restoredEvent);
        eventPublisher.publishEvent(new EventRestoredEvent(saved.getId(), saved.getPublicId(), saved.getTitle()));
        return saved;
    }

    @Transactional
    public Event deleteEvent(Event event, Instant now) {
        Event deletedEvent = event.delete(now);
        Event saved = eventRepository.save(deletedEvent);
        eventPublisher.publishEvent(new EventDeletedEvent(saved.getId(), saved.getPublicId(), saved.getTitle()));
        return saved;
    }

    @Transactional
    public int finishExpiredEvents(Instant now) {
        return eventRepository.finishExpiredEvents(EventStatus.FINISHED, EventStatus.PUBLISHED, EventState.ACTIVE, now);
    }

    @Transactional
    public void updateEventImage(Event event, MultipartFile image, Long publicId) {
        imageValidator.validateEventImage(image);
        String oldImagePath = event.getImagePath();
        Event updatedEvent;
        try (InputStream inputStream = image.getInputStream()) {
            String newImagePath = imageService.storeEventImage("events/" + publicId, inputStream);
            updatedEvent = event.updateImage(newImagePath);
        } catch (IOException e) {
            throw new ImageProcessingException("Could not process event image", e);
        }
        eventRepository.save(updatedEvent);
        imageService.deleteImage(oldImagePath);
    }

    @Transactional(readOnly = true)
    public Resource getEventImage(Event event) {
        return imageService.loadImage(event.getImagePath());
    }

    @Transactional
    public boolean purgeEvent(Event event, Instant cutoff) {
        if (!event.isPurgeable(cutoff)) {
            return false;
        }
        if (paidTicketChecker.existsPaidForEvent(event.getId())) {
            return false;
        }
        for (EventDataPurger purger : dataPurgers) {
            purger.purgeByEventId(event.getId());
        }
        eventRepository.delete(event);

        String imagePath = event.getImagePath();
        if (imagePath != null) {
            eventPublisher.publishEvent(new EventPurgedEvent(imagePath));
        }
        return true;
    }

    private void validatePublishedEventCapacity(Event event, EventUpdateData data) {
        if (event.isPublished()) {
            data.capacity().ifPresent(capacity -> {
                long participantCount = participantCounter.countJoined(event.getId());
                EventValidator.validateCapacityChange(capacity, participantCount);
            });
        }
    }

    private void validateEntryTypeChange(Event event, EventUpdateData data) {
        data.entryType().ifPresent(entryType -> EventValidator.validateEntryTypeChange(
                event.getEntryType(), entryType, () -> ticketTypeChecker.existsForEvent(event.getId())));
    }
}
