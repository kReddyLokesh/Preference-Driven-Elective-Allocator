package com.eaoptimizer.backend.enums;

/**
 * Lifecycle of a single ReallocationOffer (FR-14, FR-15).
 * PENDING offers are swept by a scheduled job; any still PENDING past their
 * responseDeadline are EXPIRED and the seat is offered to the next eligible
 * waitlisted student.
 */
public enum OfferStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    EXPIRED
}
