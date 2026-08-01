package com.eaoptimizer.backend.dto.preference;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * A student submits their full ranked list in one request.
 * Resubmitting before the window closes replaces the previous submission entirely.
 */
public record PreferenceSubmissionRequest(
        @NotEmpty(message = "At least one preference is required")
        @Valid
        List<RankedElective> rankedElectives
) {
    public record RankedElective(Long electiveId, Integer rank) {
    }
}
