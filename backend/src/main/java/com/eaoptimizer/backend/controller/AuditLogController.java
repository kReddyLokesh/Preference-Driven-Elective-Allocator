package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.audit.AuditLogResponse;
import com.eaoptimizer.backend.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-19/FR-20: audit trail, queryable by entity or actor. Restricted to ADMIN/HOD -- audit data is sensitive institutional oversight information. */
@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HOD')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping("/by-target")
    public ResponseEntity<List<AuditLogResponse>> byTarget(
            @RequestParam String entityType, @RequestParam String entityId) {
        return ResponseEntity.ok(auditLogService.findByTarget(entityType, entityId));
    }

    @GetMapping("/by-actor/{actorId}")
    public ResponseEntity<List<AuditLogResponse>> byActor(@PathVariable Long actorId) {
        return ResponseEntity.ok(auditLogService.findByActor(actorId));
    }
}
