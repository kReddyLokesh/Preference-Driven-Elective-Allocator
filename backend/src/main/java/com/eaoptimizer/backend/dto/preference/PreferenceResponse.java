package com.eaoptimizer.backend.dto.preference;

public record PreferenceResponse(
        Long electiveId,
        String electiveTitle,
        Integer rank
) {
}
