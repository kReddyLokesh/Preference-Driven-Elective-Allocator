package com.eaoptimizer.backend.entity;

import com.eaoptimizer.backend.enums.OfferStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * SRS 7.1: ReallocationOffer entity. FR-14: created when a seat opens up from
 * a drop and the next eligible waitlisted student is identified. FR-15: has
 * a responseDeadline; a scheduled sweep (see ReallocationService) expires
 * any PENDING offer past its deadline and cascades to the next student.
 */
@Entity
@Table(name = "reallocation_offers", indexes = {
        @Index(name = "idx_offer_status", columnList = "status"),
        @Index(name = "idx_offer_student", columnList = "student_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReallocationOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "elective_id", nullable = false)
    private Elective elective;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(nullable = false, updatable = false)
    private LocalDateTime offeredAt;

    @Column(nullable = false)
    private LocalDateTime responseDeadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OfferStatus status = OfferStatus.PENDING;

    /** Set when the student (or the expiry sweep) resolves this offer. */
    private LocalDateTime respondedAt;

    @PrePersist
    protected void onCreate() {
        this.offeredAt = LocalDateTime.now();
    }
}
