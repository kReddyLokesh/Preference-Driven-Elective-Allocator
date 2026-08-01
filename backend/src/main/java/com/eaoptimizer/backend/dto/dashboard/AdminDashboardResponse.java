package com.eaoptimizer.backend.dto.dashboard;

import java.util.List;

/** FR-18: admin dashboard summarizing allocation status across all electives. */
public record AdminDashboardResponse(
        boolean hasActiveAllocation,
        int totalElectives,
        int totalStudentsRegistered,
        int totalAllocated,
        int totalWaitlisted,
        int pendingReallocationOffers,
        List<ElectiveStatus> electiveStatuses
) {
    public record ElectiveStatus(
            Long electiveId,
            String title,
            String courseCode,
            String department,
            Integer semester,
            String electiveType,
            String oeSet,
            int capacity,
            int filled,
            double fillRatePercent,
            int pendingDrops
    ) {
    }
}
