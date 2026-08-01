package com.eaoptimizer.backend.enums;

/**
 * Lifecycle status of a single Allocation record (SRS 7.1: Allocation entity).
 *
 * ALLOCATED   - student currently holds this seat
 * WAITLISTED  - student was not matched to any elective (ran out of eligible
 *               preferences during deferred acceptance) and is eligible to be
 *               offered a seat if one opens up via a drop (FR-14)
 * DROPPED     - student voluntarily dropped an allocated seat (FR-13)
 * OFFERED     - a reallocation offer is currently pending on this seat/student
 *               pair (FR-14/FR-15); becomes ALLOCATED on accept or reverts to
 *               WAITLISTED on decline/expiry
 */
public enum AllocationStatus {
    ALLOCATED,
    WAITLISTED,
    DROPPED,
    OFFERED
}
