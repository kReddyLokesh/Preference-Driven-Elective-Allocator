package com.eaoptimizer.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: Preference entity. FR-2: a student's ranked list is stored as one
 * row per (student, elective) with an explicit rank, rather than a single
 * ordered array column -- this makes "what rank did student X give elective Y"
 * a simple indexed lookup, which the allocation engine and audit queries
 * (FR-20) both need.
 *
 * FR-4: editable until the registration window closes; edits replace rows
 * for that student rather than mutating rank in place, so history can be
 * reconstructed from AuditLog if needed.
 */
@Entity
@Table(name = "preferences",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_student_elective", columnNames = {"student_id", "elective_id"})
        },
        indexes = {
                @Index(name = "idx_pref_student", columnList = "student_id"),
                @Index(name = "idx_pref_elective", columnList = "elective_id")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Preference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "elective_id", nullable = false)
    private Elective elective;

    /** 1 = most preferred. Unique per student (enforced above) so ranks can't collide. */
    @Column(name = "`rank`", nullable = false)
    private Integer rank;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        // Only default this if the caller hasn't already set it explicitly.
        // PreferenceService intentionally sets one shared timestamp across an
        // entire submission batch (see its javadoc comment at the call site)
        // so the allocation engine's tiebreak reads one unambiguous instant
        // per student, not N independently-timed rows from a save() loop.
        if (this.submittedAt == null) {
            this.submittedAt = LocalDateTime.now();
        }
    }
}
