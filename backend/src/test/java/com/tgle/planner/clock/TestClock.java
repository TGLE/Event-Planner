package com.tgle.planner.clock;

import java.time.*;

public class TestClock extends Clock {

    public static final Instant DEFAULT_NOW = Instant.parse("2026-08-01T00:00:00Z");

    private Instant currentTime;

    public TestClock() {
        this(DEFAULT_NOW);
    }

    public TestClock(Instant currentTime) {
        this.currentTime = currentTime;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return currentTime;
    }

    public void setTime(Instant instant) {
        currentTime = instant;
    }

    public void advance(Duration duration) {
        currentTime = currentTime.plus(duration);
    }

    public void reset() {
        currentTime = DEFAULT_NOW;
    }
}