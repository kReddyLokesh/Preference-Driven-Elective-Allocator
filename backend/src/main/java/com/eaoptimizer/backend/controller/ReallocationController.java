package com.eaoptimizer.backend.controller;

import com.eaoptimizer.backend.dto.reallocation.ReallocationOfferResponse;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.security.CurrentUserResolver;
import com.eaoptimizer.backend.service.ReallocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** FR-13/FR-14/FR-15: student-facing drop and offer response actions. */
@RestController
@RequestMapping("/api/reallocation")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ReallocationController {

    private final ReallocationService reallocationService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping("/drop")
    public ResponseEntity<Void> dropMySeat(@RequestParam Long electiveId, Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        reallocationService.dropSeat(student, electiveId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/offers/pending")
    public ResponseEntity<List<ReallocationOfferResponse>> getPendingOffers(Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        return ResponseEntity.ok(reallocationService.getPendingOffersForStudent(student));
    }

    @PostMapping("/offers/{offerId}/accept")
    public ResponseEntity<Void> acceptOffer(@PathVariable Long offerId, Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        reallocationService.acceptOffer(student, offerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/offers/{offerId}/decline")
    public ResponseEntity<Void> declineOffer(@PathVariable Long offerId, Authentication authentication) {
        User student = currentUserResolver.resolve(authentication);
        reallocationService.declineOffer(student, offerId);
        return ResponseEntity.noContent().build();
    }
}
