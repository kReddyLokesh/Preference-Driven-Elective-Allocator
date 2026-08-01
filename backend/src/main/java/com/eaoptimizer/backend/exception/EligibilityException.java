package com.eaoptimizer.backend.exception;

/**
 * FR-3: thrown when a student attempts to rank an elective they are not
 * eligible for (CGPA or prerequisite) without explicit acknowledgment.
 * Kept distinct from BusinessRuleException so the frontend can special-case
 * this into an "I understand, submit anyway" flow rather than a hard error.
 */
public class EligibilityException extends RuntimeException {
    public EligibilityException(String message) {
        super(message);
    }
}
