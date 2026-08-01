package com.eaoptimizer.backend.dto.elective;

public record QuotaResponse(
        Long id,
        String department,
        Integer maxSeats,
        Integer maxPercentage
) {
}
