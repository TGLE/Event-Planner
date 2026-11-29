package com.tgle.planner.core.errorhandling.exception;

public class UserNotViewableException extends RuntimeException {
    public UserNotViewableException(String message) {
        super(message);
    }
}
