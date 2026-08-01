package com.eaoptimizer.backend.exception;

/**
 * Thrown for business-rule violations that aren't simple validation errors:
 * e.g. attempting to submit preferences after the registration window
 * closes (FR-4), or finalizing when no simulation has been run, or a quota
 * configuration exceeding 100% (FR-7).
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
