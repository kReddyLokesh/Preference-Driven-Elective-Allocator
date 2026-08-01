package com.eaoptimizer.backend.exception;

/** Thrown when a requested entity (User, Elective, etc.) doesn't exist. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
