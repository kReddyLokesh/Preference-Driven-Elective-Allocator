package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.dashboard.AdminDashboardResponse;
import com.eaoptimizer.backend.entity.Allocation;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.repository.AllocationRepository;
import com.eaoptimizer.backend.security.CurrentUserResolver;
import com.eaoptimizer.backend.service.AdminDashboardService;
import com.eaoptimizer.backend.service.ElectiveService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** FR-18: admin/HOD summary dashboard. FR-17: faculty's own elective roster. */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final AdminDashboardService adminDashboardService;
    private final ElectiveService electiveService;
    private final AllocationRepository allocationRepository;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/admin")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOD')")
    public ResponseEntity<AdminDashboardResponse> adminDashboard() {
        return ResponseEntity.ok(adminDashboardService.getDashboard());
    }

    /**
     * FR-17: faculty sees the finalized roster for their own assigned
     * elective. Deliberately excludes CGPA (FR-23) -- only name and rank
     * received, which is what a faculty member needs to plan for their
     * class, not academic performance data about students in other subjects.
     */
    @GetMapping("/faculty/{electiveId}/roster")
    @PreAuthorize("hasRole('FACULTY')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> facultyRoster(@PathVariable Long electiveId, Authentication authentication) {
        User faculty = currentUserResolver.resolve(authentication);
        Elective elective = electiveService.getOrThrow(electiveId);

        if (elective.getFaculty() == null || !elective.getFaculty().getId().equals(faculty.getId())) {
            throw new BusinessRuleException("You are not assigned to this elective");
        }

        List<Allocation> roster = allocationRepository.findByElectiveAndStatusAndRunActiveTrue(elective, AllocationStatus.ALLOCATED);

        return ResponseEntity.ok(roster.stream()
                .map(a -> Map.<String, Object>of(
                        "studentName", a.getStudent().getName(),
                        "studentEmail", a.getStudent().getEmail(),
                        "rankReceived", a.getRankReceived() != null ? a.getRankReceived() : "N/A"
                ))
                .toList());
    }
}
