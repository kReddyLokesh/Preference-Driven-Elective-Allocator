package com.eaoptimizer.backend.dto.allocation;

/**
 * Request payload for triggering scoped simulation or final allocation runs.
 * If fields are null or empty/ALL, allocation runs across all electives.
 */
public record AllocationRunRequest(
        Integer semester,
        String category,
        String electiveType
) {
}
