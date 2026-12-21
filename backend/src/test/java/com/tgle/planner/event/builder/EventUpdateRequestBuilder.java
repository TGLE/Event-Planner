package com.tgle.planner.event.builder;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.presentation.dto.request.EventUpdateRequest;
import org.openapitools.jackson.nullable.JsonNullable;

import java.time.Duration;
import java.time.Instant;

public final class EventUpdateRequestBuilder {

    private String title = "Updated Event";
    private JsonNullable<String> location = JsonNullable.of("Updated location");
    private JsonNullable<String> description = JsonNullable.of("Updated description");
    private JsonNullable<Instant> startTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(Duration.ofHours(1)));
    private JsonNullable<Instant> endTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(Duration.ofHours(2)));
    private JsonNullable<Integer> capacity = JsonNullable.of(100);
    private JsonNullable<EventVisibility> visibility = JsonNullable.of(EventVisibility.PUBLIC);
    private JsonNullable<EventEntryType> entryType = JsonNullable.of(EventEntryType.TICKET_REQUIRED);

    private EventUpdateRequestBuilder() {}

    public static EventUpdateRequestBuilder anEventUpdateRequest() {
        return new EventUpdateRequestBuilder();
    }

    public static EventUpdateRequestBuilder anEmptyEventUpdateRequest() {
        var builder = new EventUpdateRequestBuilder();
        builder.title = null;
        builder.location = JsonNullable.undefined();
        builder.description = JsonNullable.undefined();
        builder.startTime = JsonNullable.undefined();
        builder.endTime = JsonNullable.undefined();
        builder.capacity = JsonNullable.undefined();
        builder.visibility = JsonNullable.undefined();
        builder.entryType = JsonNullable.undefined();
        return builder;
    }

    public EventUpdateRequestBuilder withTitle(String title) {
        this.title = title;
        return this;
    }

    public EventUpdateRequestBuilder withLocation(String location) {
        this.location = JsonNullable.of(location);
        return this;
    }

    public EventUpdateRequestBuilder withDescription(String description) {
        this.description = JsonNullable.of(description);
        return this;
    }

    public EventUpdateRequestBuilder withStartTime(Instant startTime) {
        this.startTime = JsonNullable.of(startTime);
        return this;
    }

    public EventUpdateRequestBuilder withStartTimeIn(Duration startTime) {
        this.startTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(startTime));
        return this;
    }

    public EventUpdateRequestBuilder withEndTime(Instant endTime) {
        this.endTime = JsonNullable.of(endTime);
        return this;
    }

    public EventUpdateRequestBuilder withEndTimeIn(Duration endTime) {
        this.endTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(endTime));
        return this;
    }

    public EventUpdateRequestBuilder withTimeRange(Instant startTime, Instant endTime) {
        this.startTime = JsonNullable.of(startTime);
        this.endTime = JsonNullable.of(endTime);
        return this;
    }

    public EventUpdateRequestBuilder withTimeRangeIn(Duration startTime, Duration endTime) {
        this.startTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(startTime));
        this.endTime = JsonNullable.of(TestClock.DEFAULT_NOW.plus(endTime));
        return this;
    }

    public EventUpdateRequestBuilder withCapacity(Integer capacity) {
        this.capacity = JsonNullable.of(capacity);
        return this;
    }

    public EventUpdateRequestBuilder withVisibility(EventVisibility visibility) {
        this.visibility = JsonNullable.of(visibility);
        return this;
    }

    public EventUpdateRequestBuilder withEntryType(EventEntryType entryType) {
        this.entryType = JsonNullable.of(entryType);
        return this;
    }

    public EventUpdateRequest build() {
        return new EventUpdateRequest(title, location, description, startTime,
                endTime, capacity, visibility, entryType);
    }
}
