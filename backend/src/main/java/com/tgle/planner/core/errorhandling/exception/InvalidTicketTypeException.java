package com.tgle.planner.core.errorhandling.exception;

import java.util.List;

public class InvalidTicketTypeException extends RuntimeException {
    public InvalidTicketTypeException(String message) {
        super(message);
    }

    public InvalidTicketTypeException(List<String> errors) {
        super(String.join("; ", errors));
    }
}
