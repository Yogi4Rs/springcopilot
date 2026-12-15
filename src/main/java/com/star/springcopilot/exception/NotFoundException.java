package com.star.springcopilot.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException classroom(String name) {
        return new NotFoundException("Class '" + name + "' does not exist");
    }

    public static NotFoundException teacher(Long id) {
        return new NotFoundException("Teacher " + id + " does not exist");
    }

    public static NotFoundException student(Long id) {
        return new NotFoundException("Student " + id + " does not exist");
    }
}
