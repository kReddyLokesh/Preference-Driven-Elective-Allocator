package com.eaoptimizer.backend.dto.elective;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * FR-6: department-level quota, expressed as either an absolute seat count
 * or a percentage -- exactly one must be set. FR-7 (internal consistency,
 * e.g. total quota percentage across departments <= 100%) is validated at
 * the service layer since it requires looking at *all* quotas for an
 * elective together, not just this one row.
 */
public record QuotaRequest(
        @NotBlank(message = "Department is required")
        String department,

        @Min(value = 0, message = "Max seats must be non-negative")
        Integer maxSeats,

        @Min(value = 0, message = "Max percentage must be non-negative")
        Integer maxPercentage
) {
    @AssertTrue(message = "Exactly one of maxSeats or maxPercentage must be set")
    public boolean isExactlyOneLimitSet() {
        return (maxSeats != null) ^ (maxPercentage != null);
    }
}
