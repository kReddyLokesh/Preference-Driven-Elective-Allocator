package com.eaoptimizer.backend.dto.allocation;

import java.util.List;

/**
 * FR-21: what a student sees about their own outcomes -- supports multiple
 * allocations per student (one per OE set).
 */
public record StudentAllocationStatusResponse(
        boolean hasResult,
        List<AllocationItem> allocations
) {
    public record AllocationItem(
            Long electiveId,
            String electiveTitle,
            Integer rankReceived,
            String status,
            boolean canDrop,
            String oeSet
    ) {}
}
