package com.eaoptimizer.backend.dto.audit;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String actionType,
        String actorName,
        String targetEntityType,
        String targetEntityId,
        LocalDateTime timestamp,
        String details
) {
}
