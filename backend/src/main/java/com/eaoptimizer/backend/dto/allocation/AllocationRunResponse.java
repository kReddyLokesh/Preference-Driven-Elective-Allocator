package com.eaoptimizer.backend.dto.allocation;

import com.eaoptimizer.backend.enums.RunType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * FR-9/FR-10: result of a simulation or final allocation run, including
 * fairness metrics -- the distribution of students by preference rank
 * received (FR-10 explicitly calls out "how many received their 1st, 2nd,
 * 3rd choice").
 */
public record AllocationRunResponse(
        Long runId,
        RunType type,
        LocalDateTime timestamp,
        int totalStudents,
        int totalAllocated,
        int totalWaitlisted,
        /** rank (1, 2, 3, ...) -> count of students who received that rank. Null rank bucket key "waitlisted" covers unmatched students. */
        Map<String, Long> preferenceRankDistribution,
        List<ElectiveFillSummary> electiveFillSummaries,
        List<StudentAllocationResult> results
) {
    public record ElectiveFillSummary(
            Long electiveId,
            String electiveTitle,
            int capacity,
            int filled,
            double fillRatePercent
    ) {
    }

    public record StudentAllocationResult(
            Long studentId,
            String studentName,
            Long electiveId,
            String electiveTitle,
            Integer rankReceived,
            String status,
            String oeSet
    ) {
    }
}
