package com.eaoptimizer.backend.dto.elective;

import java.util.List;

/**
 * Student-facing and admin-facing elective listing.
 * slotsFilled/slotsRemaining reflect the currently-active finalized allocation (0 before any run).
 */
public record ElectiveResponse(
        Long id,
        String title,
        String description,
        String department,
        String courseCode,
        String oeSet,
        Integer capacity,
        Integer slotsFilled,
        Integer slotsRemaining,
        String facultyName,
        List<QuotaResponse> quotas,
        String electiveType,
        Integer semester
) {
}
