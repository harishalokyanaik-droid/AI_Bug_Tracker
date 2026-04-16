package com.bugtracker.exception;

public class BugNotFoundException extends RuntimeException {
    public BugNotFoundException(Long id) {
        super("Bug not found with ID: " + id);
    }
    public BugNotFoundException(String message) {
        super(message);
    }
}
