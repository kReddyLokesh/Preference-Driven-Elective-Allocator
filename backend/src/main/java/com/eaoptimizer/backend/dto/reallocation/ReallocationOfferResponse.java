package com.eaoptimizer.backend.dto.reallocation;

import java.time.LocalDateTime;

public record ReallocationOfferResponse(
        Long offerId,
        Long electiveId,
        String electiveTitle,
        LocalDateTime offeredAt,
        LocalDateTime responseDeadline,
        String status
) {
}
