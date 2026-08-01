package com.eaoptimizer.backend.entity;

import com.eaoptimizer.backend.enums.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: User entity. Covers all four roles (student/faculty/admin/HOD)
 * in a single table since the differences between them are a handful of
 * nullable fields (department) rather than distinct behavior that would
 * justify table-per-class inheritance.
 *
 * department is only meaningful for STUDENT and FACULTY; left null otherwise.
 * NOTE: this system is priority + availability based, not CGPA based --
 * there is deliberately no cgpa field here. Allocation and eligibility never
 * read academic performance.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    /** BCrypt-hashed. Never returned in any DTO. */
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** Meaningful for STUDENT and FACULTY; null for ADMIN/HOD unless relevant to your institution. */
    private String department;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Semester of the student (1 to 8). Null for ADMIN/FACULTY/HOD. */
    private Integer semester;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
