package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.allocation.AllocationRunRequest;
import com.eaoptimizer.backend.dto.allocation.AllocationRunResponse;
import com.eaoptimizer.backend.dto.allocation.StudentAllocationStatusResponse;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.security.CurrentUserResolver;
import com.eaoptimizer.backend.service.AllocationRunService;
import com.eaoptimizer.backend.service.StudentDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** FR-8/FR-9/FR-10/FR-12: allocation engine control (ADMIN). FR-21: student's own result. */
@RestController
@RequestMapping("/api/allocation")
@RequiredArgsConstructor
public class AllocationController {

    private final AllocationRunService allocationRunService;
    private final StudentDashboardService studentDashboardService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping("/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AllocationRunResponse> simulate(@RequestBody(required = false) AllocationRunRequest request,
                                                           Authentication authentication) {
        User admin = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(allocationRunService.simulate(admin, request));
    }

    @PostMapping("/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AllocationRunResponse> finalize(@RequestBody(required = false) AllocationRunRequest request,
                                                           Authentication authentication) {
        User admin = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(allocationRunService.finalizeAllocation(admin, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentAllocationStatusResponse> myStatus(Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(studentDashboardService.getMyStatus(student));
    }
}
