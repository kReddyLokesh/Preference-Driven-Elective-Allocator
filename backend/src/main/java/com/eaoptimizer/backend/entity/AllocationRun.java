package com.eaoptimizer.backend.entity;

import com.eaoptimizer.backend.enums.RunType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: AllocationRun entity. Each invocation of the allocation engine
 * (FR-8) -- whether a throwaway simulation (FR-9) or a locking final run
 * (FR-12) -- gets one row here, with a JSON snapshot of the exact elective
 * capacities/quotas/eligibility rules in effect at that moment.
 *
 * The configurationSnapshot is what makes FR-19/FR-20 (audit trail,
 * queryable to explain a decision) actually answerable months later: quotas
 * and capacities are mutable over time, so re-deriving "what were the rules
 * when this ran" from the live Quota/Elective tables would give a wrong
 * answer once an admin edits them post-hoc.
 */
@Entity
@Table(name = "allocation_runs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunType type;

    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    /**
     * JSON-serialized snapshot of elective capacities, quotas, and eligibility
     * rules at run time. Stored as LONGTEXT/TEXT rather than a native MySQL
     * JSON column for portability with older MySQL/MariaDB versions and to
     * keep the entity mapping simple; parse with Jackson when needed.
     */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String configurationSnapshot;

    /** Admin user who triggered this run. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "triggered_by", nullable = false)
    private User triggeredBy;

    /**
     * True only for the run that produced the currently-active FINAL
     * allocation. Lets other services find "the" live allocation without
     * scanning for the latest FINAL row (there should only ever be one
     * active FINAL run per registration cycle, but this makes that
     * invariant explicit and queryable rather than implied by ordering).
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean active = false;

    @PrePersist
    protected void onCreate() {
        this.timestamp = LocalDateTime.now();
    }
}
