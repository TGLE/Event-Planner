package com.tgle.planner.core.errorhandling.exception;

import java.time.Instant;

public class AlreadyCheckedInException extends ConflictException {
    public AlreadyCheckedInException(Instant checkedInAt) {
        super("Ticket was already checked in at: " + checkedInAt);
    }
}
