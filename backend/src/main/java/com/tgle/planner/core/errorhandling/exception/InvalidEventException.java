package com.tgle.planner.core.errorhandling.exception;

import lombok.Getter;

import java.util.List;

@Getter
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message) {
        super(message);
    }

    public InvalidEventException(List<String> errors) {
        super(String.join(", ", errors));
    }
}
