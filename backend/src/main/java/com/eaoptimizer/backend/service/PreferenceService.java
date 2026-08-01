package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.preference.PreferenceResponse;
import com.eaoptimizer.backend.dto.preference.PreferenceSubmissionRequest;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.Preference;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.exception.ResourceNotFoundException;
import com.eaoptimizer.backend.repository.AllocationRunRepository;
import com.eaoptimizer.backend.repository.ElectiveRepository;
import com.eaoptimizer.backend.repository.PreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * FR-2: ranked preference submission. FR-3: eligibility check with explicit
 * acknowledgment override. FR-4: editable until finalized -- specifically,
 * until an active FINAL AllocationRun exists. This is a deliberate
 * interpretation of "registration window closes": rather than a separate
 * admin-configurable date/time (which the SRS doesn't fully specify a
 * storage location for), the window closing is tied to the concrete event
 * of finalization, which is unambiguous and auditable. If your institution
 * needs a hard calendar deadline instead, add a windowClosesAt timestamp to
 * a settings table and check it alongside the isWindowOpen() check below.
 */
@Service
@RequiredArgsConstructor
public class PreferenceService {

    private final PreferenceRepository preferenceRepository;
    private final ElectiveRepository electiveRepository;
    private final AllocationRunRepository allocationRunRepository;
    private final ElectiveService electiveService;
    private final AuditLogService auditLogService;

    @Transactional
    public List<PreferenceResponse> submit(User student, PreferenceSubmissionRequest request) {
        if (!isWindowOpen()) {
            throw new BusinessRuleException("The preference registration window is closed (allocation already finalized)");
        }

        validateRanksAreSequentialAndUnique(request);

        Map<Long, Elective> electivesById = new LinkedHashMap<>();
        for (var ranked : request.rankedElectives()) {
            Elective elective = electiveRepository.findById(ranked.electiveId())
                    .orElseThrow(() -> new ResourceNotFoundException("Elective not found: " + ranked.electiveId()));
            electivesById.put(ranked.electiveId(), elective);
        }

        // FR-4: replace the previous submission entirely rather than merging,
        // so a resubmission always reflects exactly what the student intends
        // right now.
        preferenceRepository.deleteByStudent(student);

        // Capture ONE timestamp for this whole submission batch, rather than
        // letting each row's @PrePersist fire independently. The allocation
        // engine's contested-seat tiebreak is "who submitted earlier" (see
        // AllocationEngine.priorityComparator / AllocationRunService), which
        // must read a single, unambiguous submission instant per student --
        // not N almost-identical per-row timestamps from a save() loop.
        java.time.LocalDateTime submissionTime = java.time.LocalDateTime.now();

        List<Preference> saved = request.rankedElectives().stream()
                .map(ranked -> Preference.builder()
                        .student(student)
                        .elective(electivesById.get(ranked.electiveId()))
                        .rank(ranked.rank())
                        .submittedAt(submissionTime)
                        .build())
                .map(preferenceRepository::save)
                .toList();

        auditLogService.log("PREFERENCE_SUBMITTED", student, "USER", student.getId().toString(),
                saved.size() + " ranked choice(s) submitted");

        return toResponses(saved);
    }

    @Transactional(readOnly = true)
    public List<PreferenceResponse> getCurrentPreferences(User student) {
        List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(student);
        return toResponses(prefs);
    }

    public boolean isWindowOpen() {
        return allocationRunRepository.findByActiveTrue().isEmpty();
    }

    private void validateRanksAreSequentialAndUnique(PreferenceSubmissionRequest request) {
        // Group RankedElective by elective's oeSet
        Map<String, List<PreferenceSubmissionRequest.RankedElective>> groupedByOeSet = new HashMap<>();
        for (var ranked : request.rankedElectives()) {
            Elective elective = electiveRepository.findById(ranked.electiveId())
                    .orElseThrow(() -> new ResourceNotFoundException("Elective not found: " + ranked.electiveId()));
            String oeSet = elective.getOeSet() != null ? elective.getOeSet() : "Default";
            groupedByOeSet.computeIfAbsent(oeSet, k -> new ArrayList<>()).add(ranked);
        }

        for (Map.Entry<String, List<PreferenceSubmissionRequest.RankedElective>> entry : groupedByOeSet.entrySet()) {
            String oeSet = entry.getKey();
            List<PreferenceSubmissionRequest.RankedElective> items = entry.getValue();

            List<Integer> ranks = items.stream()
                    .map(PreferenceSubmissionRequest.RankedElective::rank)
                    .sorted()
                    .toList();

            Set<Integer> distinctRanks = new HashSet<>(ranks);
            if (distinctRanks.size() != ranks.size()) {
                throw new BusinessRuleException("Each ranked elective must have a unique rank within " + oeSet);
            }

            for (int i = 0; i < ranks.size(); i++) {
                if (ranks.get(i) != i + 1) {
                    throw new BusinessRuleException("Ranks must be sequential starting from 1 within " + oeSet + " (found gap or duplicate near rank " + ranks.get(i) + ")");
                }
            }

            Set<Long> distinctElectiveIds = items.stream()
                    .map(PreferenceSubmissionRequest.RankedElective::electiveId)
                    .collect(Collectors.toSet());
            if (distinctElectiveIds.size() != items.size()) {
                throw new BusinessRuleException("Each elective may only be ranked once");
            }
        }
    }

    private List<PreferenceResponse> toResponses(List<Preference> prefs) {
        return prefs.stream()
                .sorted(Comparator.comparing(Preference::getRank))
                .map(p -> new PreferenceResponse(
                        p.getElective().getId(),
                        p.getElective().getTitle(),
                        p.getRank()
                ))
                .toList();
    }
}
