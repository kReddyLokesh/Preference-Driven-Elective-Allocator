package com.eaoptimizer.backend.enums;

/**
 * Distinguishes a preview run (FR-9, non-committing) from a locked, final
 * run (FR-12, committing and notification-triggering).
 */
public enum RunType {
    SIMULATION,
    FINAL
}
