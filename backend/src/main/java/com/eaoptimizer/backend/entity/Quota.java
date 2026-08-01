package com.eaoptimizer.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SRS 7.1: Quota entity. FR-6: department-level quotas per elective, expressed
 * as either a max seat count OR a max percentage of that elective's capacity.
 * Exactly one of maxSeats / maxPercentage should be set; validated in
 * QuotaService (FR-7: internal consistency validation, e.g. sum of
 * percentage-quotas across departments for one elective must not exceed 100%).
 */
@Entity
@Table(name = "quotas", indexes = {
        @Index(name = "idx_quota_elective", columnList = "elective_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Quota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "elective_id", nullable = false)
    private Elective elective;

    @Column(nullable = false)
    private String department;

    /** Absolute cap, e.g. "at most 5 seats for CSE". Mutually exclusive with maxPercentage. */
    private Integer maxSeats;

    /** Percentage cap (0-100), e.g. "at most 30% of seats for CSE". Mutually exclusive with maxSeats. */
    private Integer maxPercentage;
}
