package com.eaoptimizer.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Elective entity. Capacity is the sole seat constraint (alongside optional quotas).
 * No prerequisite, no CGPA -- allocation is priority + availability based only.
 */
@Entity
@Table(name = "electives")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Elective {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    /** Department this elective belongs to (e.g. "CSE", "ECE"). */
    @Column(nullable = false)
    private String department;

    /** Unique course code (e.g. "CS401"). */
    @Column(nullable = false, unique = true)
    private String courseCode;

    /** Named OE set this elective belongs to (e.g. "OE-1", "OE-2"). Students rank within a set. */
    @Column(nullable = false)
    private String oeSet;

    /** Type of elective: "OE" for Open Elective, "PE" for Professional Elective. */
    @Column(name = "elective_type", nullable = false)
    @Builder.Default
    private String electiveType = "OE";

    /** Semester this elective is offered for (e.g. 5, 6, 7, 8). */
    @Column(name = "semester", nullable = false)
    @Builder.Default
    private Integer semester = 5;

    /** Total number of seats/slots available. */
    @Column(nullable = false)
    private Integer capacity;

    /** The faculty member assigned to this elective. Nullable until assigned. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id")
    private User faculty;

    /**
     * Who published this elective -- an ADMIN or a FACULTY member creating
     * their own listing. Distinct from `faculty` (the assigned instructor):
     * an admin can create an elective and assign a different faculty member
     * to teach it. Used for authorization -- a FACULTY user may only
     * edit/delete electives where createdBy is themselves; ADMIN may
     * edit/delete any elective. See ElectiveService.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
