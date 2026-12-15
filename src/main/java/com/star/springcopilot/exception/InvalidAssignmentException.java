package com.star.springcopilot.exception;

/** A teacher assignment that would break the school's rules (e.g. a class teacher who doesn't teach the class). */
public class InvalidAssignmentException extends RuntimeException {

    public InvalidAssignmentException(String message) {
        super(message);
    }
}
