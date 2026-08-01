package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.preference.PreferenceResponse;
import com.eaoptimizer.backend.dto.preference.PreferenceSubmissionRequest;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.security.CurrentUserResolver;
import com.eaoptimizer.backend.service.PreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** FR-2/FR-3/FR-4: ranked preference submission, restricted to STUDENT. */
@RestController
@RequestMapping("/api/preferences")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class PreferenceController {

    private final PreferenceService preferenceService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<List<PreferenceResponse>> getMyPreferences(Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(preferenceService.getCurrentPreferences(student));
    }

    @PostMapping
    public ResponseEntity<List<PreferenceResponse>> submit(@Valid @RequestBody PreferenceSubmissionRequest request,
                                                            Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(preferenceService.submit(student, request));
    }

    @GetMapping("/window-status")
    public ResponseEntity<Map<String, Boolean>> windowStatus() {
        return ResponseEntity.ok(Map.of("open", preferenceService.isWindowOpen()));
    }
}
