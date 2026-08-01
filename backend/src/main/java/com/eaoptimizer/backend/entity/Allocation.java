package com.eaoptimizer.backend.entity;

import com.eaoptimizer.backend.enums.AllocationStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: Allocation entity. One row per (run, student) capturing the
 * outcome of the matching algorithm for that student in that run.
 *
 * elective is nullable: a WAITLISTED student has no elective assigned.
 * rankReceived is nullable for the same reason, and also lets FR-21's
 * "you received your 2nd choice" notification be generated directly from
 * this field rather than re-deriving it from Preference at notification time.
 */
@Entity
@Table(name = "allocations", indexes = {
        @Index(name = "idx_alloc_run", columnList = "run_id"),
        @Index(name = "idx_alloc_student", columnList = "student_id"),
        @Index(name = "idx_alloc_elective", columnList = "elective_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private AllocationRun run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "elective_id")
    private Elective elective;

    /** 1 = student's 1st choice, etc. Null if WAITLISTED. Drives FR-10 and FR-21. */
    private Integer rankReceived;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AllocationStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime decidedAt;

    @Column(name = "oe_set", length = 50)
    private String oeSet;

    @PrePersist
    protected void onCreate() {
        this.decidedAt = LocalDateTime.now();
    }
}
