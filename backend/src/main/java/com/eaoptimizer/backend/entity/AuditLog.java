package com.eaoptimizer.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: AuditLog entity. NFR "Auditability": every allocation-affecting
 * action shall be logged and immutable once written. This entity has no
 * update/delete path anywhere in the codebase by design -- AuditLogService
 * only ever calls save() to insert new rows, and no repository method or
 * controller endpoint exposes mutation. If you add new write paths later,
 * keep it that way; treat this table as append-only.
 *
 * targetEntityType + targetEntityId together identify what was acted on
 * (e.g., "ELECTIVE", "42") so FR-20 (query by student or elective) can
 * filter without parsing free-text.
 */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_target", columnList = "target_entity_type, target_entity_id"),
        @Index(name = "idx_audit_actor", columnList = "actor_id"),
        @Index(name = "idx_audit_timestamp", columnList = "timestamp")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** e.g. "PREFERENCE_SUBMITTED", "ALLOCATION_FINALIZED", "SEAT_DROPPED", "OFFER_EXPIRED" */
    @Column(nullable = false)
    private String actionType;

    /** User who performed the action. Null for system-triggered actions (e.g., the expiry sweep). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Column(name = "target_entity_type", nullable = false)
    private String targetEntityType;

    @Column(name = "target_entity_id")
    private String targetEntityId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    /** Free-text/JSON details: constraints in effect, before/after values, etc. (FR-19). */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String details;

    @PrePersist
    protected void onCreate() {
        this.timestamp = LocalDateTime.now();
    }
}
