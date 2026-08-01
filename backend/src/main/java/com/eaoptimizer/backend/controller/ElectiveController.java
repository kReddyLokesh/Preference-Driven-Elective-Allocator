package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.elective.ElectiveRequest;
import com.eaoptimizer.backend.dto.elective.ElectiveResponse;
import com.eaoptimizer.backend.dto.elective.QuotaRequest;
import com.eaoptimizer.backend.dto.elective.QuotaResponse;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.security.CurrentUserResolver;
import com.eaoptimizer.backend.service.ElectiveService;
import com.eaoptimizer.backend.service.QuotaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-1: listing (any authenticated role). FR-5: ADMIN or FACULTY can publish/edit electives (ownership enforced in ElectiveService). FR-6/FR-7: quota policy stays ADMIN-only. */
@RestController
@RequestMapping("/api/electives")
@RequiredArgsConstructor
public class ElectiveController {

    private final ElectiveService electiveService;
    private final QuotaService quotaService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping
    public ResponseEntity<List<ElectiveResponse>> listAll() {
        return ResponseEntity.ok(electiveService.listAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ElectiveResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(electiveService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ElectiveResponse> create(@Valid @RequestBody ElectiveRequest request, Authentication authentication) {
        User actor = currentUserResolver.resolve(authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(electiveService.create(request, actor));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ElectiveResponse> update(@PathVariable Long id, @Valid @RequestBody ElectiveRequest request,
                                                    Authentication authentication) {
        User actor = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(electiveService.update(id, request, actor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        User actor = currentUserResolver.resolve(authentication);
        electiveService.delete(id, actor);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/quotas")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOD')")
    public ResponseEntity<List<QuotaResponse>> getQuotas(@PathVariable Long id) {
        return ResponseEntity.ok(quotaService.getQuotas(id));
    }

    @PutMapping("/{id}/quotas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<QuotaResponse>> setQuotas(@PathVariable Long id, @Valid @RequestBody List<QuotaRequest> requests,
                                                          Authentication authentication) {
        User admin = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(quotaService.setQuotas(id, requests, admin));
    }
}
