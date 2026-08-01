package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.audit.AuditLogResponse;
import com.eaoptimizer.backend.entity.AuditLog;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * FR-19: single entry point for writing audit entries. Every allocation-
 * affecting action in the system should call log() here rather than
 * constructing AuditLog rows directly, so there is exactly one code path
 * that ever calls auditLogRepository.save() -- making the "append-only,
 * immutable" invariant on AuditLog (see entity javadoc) easy to verify by
 * inspection: grep the codebase for AuditLogRepository usage and this
 * class should be the only hit.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /** actor may be null for system-triggered actions (e.g. the reallocation expiry sweep). */
    public void log(String actionType, User actor, String targetEntityType, String targetEntityId, String details) {
        AuditLog entry = AuditLog.builder()
                .actionType(actionType)
                .actor(actor)
                .targetEntityType(targetEntityType)
                .targetEntityId(targetEntityId)
                .details(details)
                .build();
        auditLogRepository.save(entry);
    }

    /** Convenience overload for system-triggered actions with no human actor. */
    public void logSystem(String actionType, String targetEntityType, String targetEntityId, String details) {
        log(actionType, null, targetEntityType, targetEntityId, details);
    }

    /** FR-20: query audit history for a specific entity (e.g. "show me everything that happened to Elective #7"). */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> findByTarget(String targetEntityType, String targetEntityId) {
        return auditLogRepository
                .findByTargetEntityTypeAndTargetEntityIdOrderByTimestampDesc(targetEntityType, targetEntityId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** FR-20: query everything a specific user has done. */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> findByActor(Long actorId) {
        return auditLogRepository.findByActorIdOrderByTimestampDesc(actorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getActionType(),
                log.getActor() != null ? log.getActor().getName() : "System",
                log.getTargetEntityType(),
                log.getTargetEntityId(),
                log.getTimestamp(),
                log.getDetails()
        );
    }
}
