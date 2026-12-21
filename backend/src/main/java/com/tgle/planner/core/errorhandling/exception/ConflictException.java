package com.tgle.planner.core.errorhandling.exception;

import java.util.List;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(List<String> errors) {
        super(String.join("; ", errors));
    }
}
