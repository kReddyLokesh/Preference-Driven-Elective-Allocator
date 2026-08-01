package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.reallocation.ReallocationOfferResponse;
import com.eaoptimizer.backend.entity.*;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.enums.OfferStatus;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.exception.ResourceNotFoundException;
import com.eaoptimizer.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * FR-13: students may drop an allocated seat within a configurable window.
 * FR-14: when a seat opens up (via drop or a declined/expired offer), the
 * next eligible waitlisted student -- by the SAME priority rule
 * AllocationEngine uses (earlier preferencesSubmittedAt wins; see
 * AllocationEngine.priorityComparator) -- is offered the seat. FR-15: each
 * offer has a response deadline; a scheduled sweep expires stale offers and
 * cascades to the next candidate automatically.
 *
 * Deliberately reuses AllocationEngine's exact priority rule rather than
 * re-deriving a different "fairness" rule here -- using two different
 * priority definitions for the initial match versus the waitlist cascade
 * would be an easy way to accidentally produce results that contradict
 * each other (e.g. a student who lost a seat during initial matching due
 * to priority order, then "jumps the queue" during reallocation because a
 * different rule was used). Priority + availability only -- no CGPA is
 * read anywhere in this class.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReallocationService {

    private final AllocationRepository allocationRepository;
    private final AllocationRunRepository allocationRunRepository;
    private final ReallocationOfferRepository offerRepository;
    private final PreferenceRepository preferenceRepository;
    private final ElectiveService electiveService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Value("${app.drop.window-hours}")
    private long dropWindowHours;

    @Value("${app.reallocation.response-window-hours}")
    private long responseWindowHours;

    /** FR-13: student voluntarily drops their currently allocated seat. */
    @Transactional
    public void dropSeat(User student, Long electiveId) {
        AllocationRun activeRun = allocationRunRepository.findByActiveTrue()
                .orElseThrow(() -> new BusinessRuleException("No finalized allocation exists yet"));

        List<Allocation> studentAllocations = allocationRepository.findByRunAndStudent(activeRun, student);
        Allocation allocation = studentAllocations.stream()
                .filter(a -> a.getElective() != null && a.getElective().getId().equals(electiveId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("You have no allocation for this elective in the current run"));

        if (allocation.getStatus() != AllocationStatus.ALLOCATED) {
            throw new BusinessRuleException("You do not currently hold an allocated seat to drop");
        }

        LocalDateTime dropDeadline = activeRun.getTimestamp().plusHours(dropWindowHours);
        if (LocalDateTime.now().isAfter(dropDeadline)) {
            throw new BusinessRuleException("The drop window for this allocation cycle has closed");
        }

        Elective vacatedElective = allocation.getElective();
        allocation.setStatus(AllocationStatus.DROPPED);
        allocation.setElective(null);
        allocation.setRankReceived(null);
        allocationRepository.save(allocation);

        auditLogService.log("SEAT_DROPPED", student, "ELECTIVE", vacatedElective.getId().toString(),
                "Student " + student.getId() + " dropped their seat in " + vacatedElective.getTitle());

        offerNextWaitlistedStudent(activeRun, vacatedElective);
    }

    /** Student accepts a pending offer: the seat becomes theirs, offer marked ACCEPTED. */
    @Transactional
    public void acceptOffer(User student, Long offerId) {
        ReallocationOffer offer = getPendingOfferOrThrow(offerId, student);

        AllocationRun activeRun = allocationRunRepository.findByActiveTrue()
                .orElseThrow(() -> new BusinessRuleException("No active allocation run"));

        List<Allocation> studentAllocations = allocationRepository.findByRunAndStudent(activeRun, student);

        String targetOeSet = offer.getElective().getOeSet();
        Allocation allocation = studentAllocations.stream()
                .filter(a -> targetOeSet.equals(a.getOeSet()))
                .findFirst()
                .orElse(null);

        if (allocation == null) {
            allocation = studentAllocations.stream()
                    .filter(a -> a.getStatus() == AllocationStatus.WAITLISTED || a.getStatus() == AllocationStatus.DROPPED)
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("No waitlisted or dropped allocation record found for this student"));
        }

        allocation.setElective(offer.getElective());
        allocation.setStatus(AllocationStatus.ALLOCATED);
        
        List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(student);
        Integer rank = null;
        for (int i = 0; i < prefs.size(); i++) {
            if (prefs.get(i).getElective().getId().equals(offer.getElective().getId())) {
                rank = prefs.get(i).getRank();
                break;
            }
        }
        allocation.setRankReceived(rank);
        allocationRepository.save(allocation);

        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(LocalDateTime.now());
        offerRepository.save(offer);

        auditLogService.log("REALLOCATION_OFFER_ACCEPTED", student, "ELECTIVE", offer.getElective().getId().toString(),
                "Student " + student.getId() + " accepted offer #" + offer.getId());
    }

    /** Student declines: offer marked DECLINED, seat cascades to the next waitlisted student. */
    @Transactional
    public void declineOffer(User student, Long offerId) {
        ReallocationOffer offer = getPendingOfferOrThrow(offerId, student);

        offer.setStatus(OfferStatus.DECLINED);
        offer.setRespondedAt(LocalDateTime.now());
        offerRepository.save(offer);

        auditLogService.log("REALLOCATION_OFFER_DECLINED", student, "ELECTIVE", offer.getElective().getId().toString(),
                "Student " + student.getId() + " declined offer #" + offer.getId());

        AllocationRun activeRun = allocationRunRepository.findByActiveTrue().orElse(null);
        if (activeRun != null) {
            offerNextWaitlistedStudent(activeRun, offer.getElective());
        }
    }

    /**
     * FR-15: scheduled sweep for offers past their response deadline.
     * Runs every 15 minutes; interval is a reasonable balance between
     * promptness (students shouldn't wait long past their deadline for a
     * cascade) and not hammering the database -- adjust via the fixedDelay
     * value if your institution needs tighter turnaround.
     */
    @Scheduled(fixedDelay = 15 * 60 * 1000)
    @Transactional
    public void expireStaleOffers() {
        List<ReallocationOffer> stale = offerRepository.findByStatusAndResponseDeadlineBefore(
                OfferStatus.PENDING, LocalDateTime.now());

        for (ReallocationOffer offer : stale) {
            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(LocalDateTime.now());
            offerRepository.save(offer);

            auditLogService.logSystem("REALLOCATION_OFFER_EXPIRED", "ELECTIVE", offer.getElective().getId().toString(),
                    "Offer #" + offer.getId() + " to student " + offer.getStudent().getId() + " expired unanswered");

            allocationRunRepository.findByActiveTrue().ifPresent(activeRun ->
                    offerNextWaitlistedStudent(activeRun, offer.getElective()));
        }
    }

    /**
     * FR-14: finds the highest-priority WAITLISTED student who (a) ranked
     * this elective and (b) is still eligible for it, and creates a new
     * PENDING offer for them. If no such student exists, the seat simply
     * remains open (visible via the admin dashboard's fill-rate).
     */
    private void offerNextWaitlistedStudent(AllocationRun run, Elective elective) {
        List<Allocation> waitlisted = allocationRepository.findByRunAndStatus(run, AllocationStatus.WAITLISTED);

        List<User> eligibleCandidates = waitlisted.stream()
                .filter(a -> elective.getOeSet().equals(a.getOeSet())) // Must be waitlisted for this specific OE set
                .map(Allocation::getStudent)
                .filter(s -> {
                    // Must have ranked this specific elective
                    List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(s);
                    return prefs.stream().anyMatch(p -> p.getElective().getId().equals(elective.getId()));
                })
                .toList();

        // Batch-fetch each candidate's submission timestamp up front rather
        // than querying inside the comparator per comparison. All of a
        // student's Preference rows share one timestamp (PreferenceService
        // stamps a whole submission batch at once), so the first row is exact.
        Map<Long, LocalDateTime> submittedAtByStudentId = new HashMap<>();
        for (User candidate : eligibleCandidates) {
            List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(candidate);
            if (!prefs.isEmpty()) {
                submittedAtByStudentId.put(candidate.getId(), prefs.get(0).getSubmittedAt());
            }
        }

        // Same priority rule as AllocationEngine.priorityComparator: earlier
        // submission wins, student ID ascending as a last-resort deterministic
        // tiebreak for identical timestamps. A candidate with no preferences on
        // record (shouldn't normally happen for a WAITLISTED allocation, but
        // guarded defensively) sorts last via LocalDateTime.MAX.
        Optional<User> nextCandidate = eligibleCandidates.stream()
                .min(Comparator
                        .comparing((User u) -> submittedAtByStudentId.getOrDefault(u.getId(), LocalDateTime.MAX))
                        .thenComparing(User::getId));

        if (nextCandidate.isEmpty()) {
            log.info("No eligible waitlisted candidate found for elective {} after a seat opened up", elective.getId());
            return;
        }

        User candidate = nextCandidate.get();

        // Guard against creating a duplicate PENDING offer for the same
        // (elective, student) pair if this method is somehow invoked twice
        // for the same vacancy (e.g. a race between the scheduled sweep and
        // a manual decline happening in the same window).
        boolean alreadyHasPendingOffer = offerRepository
                .findByElectiveAndStudentAndStatus(elective, candidate, OfferStatus.PENDING)
                .isPresent();
        if (alreadyHasPendingOffer) {
            return;
        }

        ReallocationOffer offer = ReallocationOffer.builder()
                .elective(elective)
                .student(candidate)
                .responseDeadline(LocalDateTime.now().plusHours(responseWindowHours))
                .status(OfferStatus.PENDING)
                .build();
        offer = offerRepository.save(offer);

        auditLogService.logSystem("REALLOCATION_OFFER_CREATED", "ELECTIVE", elective.getId().toString(),
                "Offered to student " + candidate.getId() + ", deadline " + offer.getResponseDeadline());

        notificationService.notifyReallocationOffer(offer);
    }

    @Transactional(readOnly = true)
    public List<ReallocationOfferResponse> getPendingOffersForStudent(User student) {
        return offerRepository.findByStudentAndStatus(student, OfferStatus.PENDING).stream()
                .map(o -> new ReallocationOfferResponse(
                        o.getId(), o.getElective().getId(), o.getElective().getTitle(),
                        o.getOfferedAt(), o.getResponseDeadline(), o.getStatus().name()))
                .toList();
    }

    private ReallocationOffer getPendingOfferOrThrow(Long offerId, User student) {
        ReallocationOffer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found: " + offerId));

        if (!offer.getStudent().getId().equals(student.getId())) {
            throw new BusinessRuleException("This offer does not belong to you");
        }
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new BusinessRuleException("This offer is no longer pending (status: " + offer.getStatus() + ")");
        }
        return offer;
    }
}
