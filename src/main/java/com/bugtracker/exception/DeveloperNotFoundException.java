package com.bugtracker.exception;

public class DeveloperNotFoundException extends RuntimeException {
    public DeveloperNotFoundException(Long id) {
        super("Developer not found with ID: " + id);
    }
    public DeveloperNotFoundException(String message) {
        super(message);
    }
}
