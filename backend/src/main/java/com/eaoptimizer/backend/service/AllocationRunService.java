package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.allocation.AllocationRunRequest;
import com.eaoptimizer.backend.dto.allocation.AllocationRunResponse;
import com.eaoptimizer.backend.entity.*;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.enums.Role;
import com.eaoptimizer.backend.enums.RunType;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.exception.ResourceNotFoundException;
import com.eaoptimizer.backend.repository.*;
import com.eaoptimizer.backend.service.engine.AllocationEngine;
import com.eaoptimizer.backend.service.engine.EngineTypes;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AllocationRunService {

    private final AllocationEngine allocationEngine;
    private final UserRepository userRepository;
    private final ElectiveRepository electiveRepository;
    private final QuotaRepository quotaRepository;
    private final PreferenceRepository preferenceRepository;
    private final AllocationRunRepository allocationRunRepository;
    private final AllocationRepository allocationRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** FR-9: non-committing preview run. Persists an AllocationRun/Allocation set for inspection. */
    @Transactional
    public AllocationRunResponse simulate(User admin, AllocationRunRequest request) {
        return executeRun(admin, RunType.SIMULATION, request);
    }

    /** Overloaded simulation for backward compatibility. */
    @Transactional
    public AllocationRunResponse simulate(User admin) {
        return simulate(admin, null);
    }

    /**
     * FR-12: locks in a final allocation for the specified scope (or all).
     */
    @Transactional
    public AllocationRunResponse finalizeAllocation(User admin, AllocationRunRequest request) {
        AllocationRunResponse response = executeRun(admin, RunType.FINAL, request);

        AllocationRun run = allocationRunRepository.findById(response.runId())
                .orElseThrow(() -> new ResourceNotFoundException("Run not found immediately after creation: " + response.runId()));
        run.setActive(true);
        allocationRunRepository.save(run);

        notificationService.notifyAllocationResults(run);

        auditLogService.log("ALLOCATION_FINALIZED", admin, "ALLOCATION_RUN", run.getId().toString(),
                "Finalized with " + response.totalAllocated() + " allocated, " + response.totalWaitlisted() + " waitlisted");

        return response;
    }

    /** Overloaded finalization for backward compatibility. */
    @Transactional
    public AllocationRunResponse finalizeAllocation(User admin) {
        return finalizeAllocation(admin, null);
    }

    private AllocationRunResponse executeRun(User admin, RunType type, AllocationRunRequest request) {
        List<User> allStudents = userRepository.findByRole(Role.STUDENT);
        List<Elective> allElectives = electiveRepository.findAll();

        if (allElectives.isEmpty()) {
            throw new BusinessRuleException("Cannot run allocation: no electives have been configured");
        }

        // Apply Scope Filters
        final Integer targetSem = (request != null && request.semester() != null && request.semester() > 0)
                ? request.semester() : null;
        final String targetCategory = (request != null && request.category() != null && !"ALL".equalsIgnoreCase(request.category()))
                ? request.category().trim() : null;
        final String targetType = (request != null && request.electiveType() != null && !"ALL".equalsIgnoreCase(request.electiveType()))
                ? request.electiveType().trim() : null;

        List<Elective> filteredElectives = allElectives.stream()
                .filter(e -> targetSem == null || Objects.equals(e.getSemester(), targetSem))
                .filter(e -> targetCategory == null || e.getOeSet().equalsIgnoreCase(targetCategory))
                .filter(e -> targetType == null || (e.getElectiveType() != null && e.getElectiveType().equalsIgnoreCase(targetType)))
                .toList();

        if (filteredElectives.isEmpty()) {
            throw new BusinessRuleException("No electives match the selected scope (Semester: "
                    + (targetSem != null ? targetSem : "All") + ", Category: "
                    + (targetCategory != null ? targetCategory : "All") + ", Type: "
                    + (targetType != null ? targetType : "All") + ")");
        }

        List<User> targetStudents = allStudents.stream()
                .filter(s -> targetSem == null || s.getSemester() == null || Objects.equals(s.getSemester(), targetSem))
                .toList();

        String configSnapshot = buildConfigSnapshot(filteredElectives);

        AllocationRun run = AllocationRun.builder()
                .type(type)
                .triggeredBy(admin)
                .configurationSnapshot(configSnapshot)
                .active(false)
                .build();
        run = allocationRunRepository.save(run);

        // Get unique OE sets present in filtered electives
        Set<String> oeSets = filteredElectives.stream()
                .map(Elective::getOeSet)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (oeSets.isEmpty()) {
            oeSets = Set.of("Default");
        }

        Map<Long, User> studentsById = targetStudents.stream().collect(Collectors.toMap(User::getId, s -> s));
        Map<Long, Elective> electivesById = filteredElectives.stream().collect(Collectors.toMap(Elective::getId, e -> e));
        List<Allocation> allocations = new ArrayList<>();

        for (String oeSet : oeSets) {
            List<Elective> setElectives = filteredElectives.stream()
                    .filter(e -> oeSet.equals(e.getOeSet()))
                    .toList();
            if (setElectives.isEmpty()) continue;

            Map<Long, EngineTypes.ElectiveInput> engineElectives = buildEngineElectives(setElectives);
            List<EngineTypes.StudentInput> engineStudents = buildEngineStudentsForOeSet(targetStudents, setElectives);

            List<EngineTypes.AllocationResult> engineResults = allocationEngine.run(engineStudents, engineElectives);

            for (EngineTypes.AllocationResult result : engineResults) {
                Allocation allocation = Allocation.builder()
                        .run(run)
                        .student(studentsById.get(result.studentId()))
                        .elective(result.electiveId() != null ? electivesById.get(result.electiveId()) : null)
                        .rankReceived(result.rankReceived())
                        .status(result.electiveId() != null ? AllocationStatus.ALLOCATED : AllocationStatus.WAITLISTED)
                        .oeSet(oeSet)
                        .build();
                allocations.add(allocationRepository.save(allocation));
            }
        }

        return buildResponse(run, allocations, filteredElectives);
    }

    /**
     * Resolves each elective's department quotas to absolute seat counts.
     * A maxPercentage quota is converted via floor(capacity * pct / 100);
     * flooring (rather than rounding) is the conservative choice so a
     * department's cap never silently exceeds the intended percentage due
     * to rounding up.
     */
    private Map<Long, EngineTypes.ElectiveInput> buildEngineElectives(List<Elective> electives) {
        Map<Long, EngineTypes.ElectiveInput> result = new LinkedHashMap<>();
        for (Elective e : electives) {
            List<Quota> quotas = quotaRepository.findByElective(e);
            Map<String, Integer> deptMaxSeats = new LinkedHashMap<>();
            for (Quota q : quotas) {
                int seats = q.getMaxSeats() != null
                        ? q.getMaxSeats()
                        : (e.getCapacity() * q.getMaxPercentage()) / 100;
                deptMaxSeats.put(q.getDepartment(), seats);
            }
            result.put(e.getId(), new EngineTypes.ElectiveInput(
                    e.getId(), e.getCapacity(),
                    deptMaxSeats.isEmpty() ? null : deptMaxSeats
            ));
        }
        return result;
    }

    private List<EngineTypes.StudentInput> buildEngineStudents(List<User> students) {
        List<EngineTypes.StudentInput> result = new ArrayList<>();
        for (User s : students) {
            List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(s);
            List<Long> rankedElectiveIds = prefs.stream().map(p -> p.getElective().getId()).toList();

            // All rows from one submission share the same submittedAt.
            java.time.LocalDateTime submittedAt = prefs.isEmpty()
                    ? java.time.LocalDateTime.MAX
                    : prefs.get(0).getSubmittedAt();

            result.add(new EngineTypes.StudentInput(
                    s.getId(),
                    s.getDepartment(),
                    rankedElectiveIds,
                    submittedAt
            ));
        }
        return result;
    }

    private List<EngineTypes.StudentInput> buildEngineStudentsForOeSet(List<User> students, List<Elective> filteredElectives) {
        Set<Long> allowedElectiveIds = filteredElectives.stream().map(Elective::getId).collect(Collectors.toSet());
        List<EngineTypes.StudentInput> result = new ArrayList<>();
        for (User s : students) {
            List<Preference> prefs = preferenceRepository.findByStudentOrderByRankAsc(s);
            List<Long> rankedElectiveIds = prefs.stream()
                    .map(p -> p.getElective().getId())
                    .filter(allowedElectiveIds::contains)
                    .toList();

            // All rows from one submission share the same submittedAt.
            java.time.LocalDateTime submittedAt = prefs.isEmpty()
                    ? java.time.LocalDateTime.MAX
                    : prefs.get(0).getSubmittedAt();

            result.add(new EngineTypes.StudentInput(
                    s.getId(),
                    s.getDepartment(),
                    rankedElectiveIds,
                    submittedAt
            ));
        }
        return result;
    }

    private String buildConfigSnapshot(List<Elective> electives) {
        try {
            List<Map<String, Object>> snapshot = new ArrayList<>();
            for (Elective e : electives) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("electiveId", e.getId());
                entry.put("title", e.getTitle());
                entry.put("courseCode", e.getCourseCode());
                entry.put("oeSet", e.getOeSet());
                entry.put("capacity", e.getCapacity());
                entry.put("quotas", quotaRepository.findByElective(e).stream()
                        .map(q -> Map.of("department", q.getDepartment(),
                                "maxSeats", String.valueOf(q.getMaxSeats()),
                                "maxPercentage", String.valueOf(q.getMaxPercentage())))
                        .toList());
                snapshot.add(entry);
            }
            return objectMapper.writeValueAsString(snapshot);
        } catch (Exception ex) {
            // Snapshot failure shouldn't block the run itself -- this is
            // supplementary audit data, not required for correctness of the
            // allocation. Log a placeholder rather than throwing.
            return "{\"error\": \"snapshot serialization failed: " + ex.getMessage() + "\"}";
        }
    }

    private AllocationRunResponse buildResponse(AllocationRun run, List<Allocation> allocations, List<Elective> electives) {
        int totalStudents = allocations.size();
        int totalAllocated = (int) allocations.stream().filter(a -> a.getStatus() == AllocationStatus.ALLOCATED).count();
        int totalWaitlisted = totalStudents - totalAllocated;

        // FR-10: distribution of students by rank received.
        Map<String, Long> rankDistribution = new TreeMap<>();
        for (Allocation a : allocations) {
            String key = a.getRankReceived() != null ? "rank_" + a.getRankReceived() : "waitlisted";
            rankDistribution.merge(key, 1L, Long::sum);
        }

        Map<Long, List<Allocation>> byElective = allocations.stream()
                .filter(a -> a.getElective() != null)
                .collect(Collectors.groupingBy(a -> a.getElective().getId()));

        List<AllocationRunResponse.ElectiveFillSummary> fillSummaries = electives.stream()
                .map(e -> {
                    int filled = byElective.getOrDefault(e.getId(), List.of()).size();
                    double fillRate = e.getCapacity() == 0 ? 0.0 : (filled * 100.0) / e.getCapacity();
                    return new AllocationRunResponse.ElectiveFillSummary(e.getId(), e.getTitle(), e.getCapacity(), filled, fillRate);
                })
                .toList();

        List<AllocationRunResponse.StudentAllocationResult> results = allocations.stream()
                .map(a -> new AllocationRunResponse.StudentAllocationResult(
                        a.getStudent().getId(),
                        a.getStudent().getName(),
                        a.getElective() != null ? a.getElective().getId() : null,
                        a.getElective() != null ? a.getElective().getTitle() : null,
                        a.getRankReceived(),
                        a.getStatus().name(),
                        a.getOeSet()
                ))
                .toList();

        return new AllocationRunResponse(
                run.getId(), run.getType(), run.getTimestamp(),
                totalStudents, totalAllocated, totalWaitlisted,
                rankDistribution, fillSummaries, results
        );
    }
}
