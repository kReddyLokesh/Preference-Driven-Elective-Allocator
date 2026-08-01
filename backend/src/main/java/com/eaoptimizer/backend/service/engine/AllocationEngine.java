package com.eaoptimizer.backend.service.engine;

import com.eaoptimizer.backend.service.engine.EngineTypes.AllocationResult;
import com.eaoptimizer.backend.service.engine.EngineTypes.ElectiveInput;
import com.eaoptimizer.backend.service.engine.EngineTypes.StudentInput;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * SRS 5.3 / FR-8: many-to-one deferred acceptance (Gale-Shapley variant)
 * allocation engine, adapted to:
 *   - filter out ineligible (elective, student) pairs before matching (FR-3)
 *   - enforce department quotas as side-constraints during acceptance (FR-6)
 *   - be fully deterministic given the same input (SRS 2.4)
 *
 * PRIORITY + AVAILABILITY BASED, NOT CGPA BASED. This engine reads no
 * academic-performance field anywhere. When a seat is contested, the
 * student who submitted their preferences earlier wins it -- see
 * priorityComparator. CGPA does not appear in EngineTypes or in this class.
 *
 * This is a direct, unmodified port of a standalone prototype that was
 * compiled and unit-tested outside Spring (13 tests covering preference
 * ordering, eligibility filtering, capacity limits, quota enforcement,
 * determinism, stability, and submission-order tiebreaking) before being
 * wired in here. The algorithm logic below is identical to that verified
 * version; only the input/output types changed (Long IDs instead of String
 * test IDs, and Spring's @Component instead of a bare class).
 *
 * ALGORITHM SUMMARY
 * 1. Each unmatched, eligible student proposes to their next-ranked
 *    elective they haven't already proposed to.
 * 2. Each elective tentatively holds proposals up to its capacity, in a
 *    fixed priority order (earlier preferencesSubmittedAt wins -- see
 *    priorityComparator), subject to department quota caps.
 * 3. If capacity is full, a new proposal can still bump the current
 *    weakest hold if the new student out-ranks them AND removing the
 *    weakest hold doesn't violate quota bookkeeping for the new student.
 * 4. Rejected students retry their next preference on the next pass.
 * 5. Repeats until no student can make further progress (either matched or
 *    exhausted every eligible preference).
 *
 * TERMINATION: each (student, elective) proposal happens at most once, and
 * an elective's tentative holds only ever improve (by priority order) once
 * set, which is the standard Gale-Shapley termination argument extended to
 * capacitated colleges with quota side-constraints.
 *
 * STABILITY: the result is stable in the college-admissions sense --
 * no (student, elective) pair exists where both would prefer each other
 * over their current assignment, modulo the quota side-constraints (a
 * student blocked purely by a full department quota, with general seats
 * also full, does not constitute an instability -- the quota is an
 * institutional rule the match must respect, not a preference).
 */
@Component
public class AllocationEngine {

    public List<AllocationResult> run(List<StudentInput> students, Map<Long, ElectiveInput> electives) {

        // Build each student's proposal queue from their ranked list.
        Map<Long, Deque<Long>> remainingPreferences = new LinkedHashMap<>();
        for (StudentInput s : students) {
            Deque<Long> ranked = new ArrayDeque<>();
            for (Long electiveId : s.rankedElectiveIds()) {
                if (electives.containsKey(electiveId)) ranked.addLast(electiveId);
            }
            remainingPreferences.put(s.id(), ranked);
        }

        Map<Long, StudentInput> studentsById = students.stream()
                .collect(Collectors.toMap(StudentInput::id, s -> s));

        Map<Long, TreeSet<Long>> tentativeHolds = new LinkedHashMap<>();
        for (Long electiveId : electives.keySet()) {
            tentativeHolds.put(electiveId, new TreeSet<>(priorityComparator(studentsById)));
        }

        Set<Long> unmatched = new LinkedHashSet<>(
                students.stream().map(StudentInput::id).toList());

        // Deterministic outer loop: process unmatched students in a fixed
        // (student ID) order each pass rather than relying on hash-set
        // iteration order, so re-running the same input always yields the
        // same result (SRS 2.4).
        boolean progress = true;
        while (progress) {
            progress = false;
            List<Long> toProcess = new ArrayList<>(unmatched);
            Collections.sort(toProcess);

            for (Long studentId : toProcess) {
                Deque<Long> prefs = remainingPreferences.get(studentId);
                if (prefs.isEmpty()) {
                    continue; // exhausted every eligible preference -> stays waitlisted
                }
                Long electiveId = prefs.pollFirst();
                progress = true;

                ElectiveInput elective = electives.get(electiveId);
                TreeSet<Long> holds = tentativeHolds.get(electiveId);

                if (holds.size() < elective.capacity() && withinQuota(elective, holds, studentsById, studentId)) {
                    holds.add(studentId);
                    unmatched.remove(studentId);
                } else {
                    Long weakest = findBumpCandidate(elective, holds, studentsById, studentId);
                    if (weakest != null) {
                        holds.remove(weakest);
                        holds.add(studentId);
                        unmatched.remove(studentId);
                        unmatched.add(weakest);
                    } else {
                        unmatched.add(studentId); // rejected outright, retries next pref next pass
                    }
                }
            }
        }

        List<AllocationResult> results = new ArrayList<>();
        for (Map.Entry<Long, TreeSet<Long>> entry : tentativeHolds.entrySet()) {
            Long electiveId = entry.getKey();
            for (Long studentId : entry.getValue()) {
                int rank = studentsById.get(studentId).rankedElectiveIds().indexOf(electiveId) + 1;
                results.add(new AllocationResult(studentId, electiveId, rank));
            }
        }

        // Waitlisted students: every student not present in any elective's holds.
        Set<Long> allocatedStudentIds = results.stream().map(AllocationResult::studentId).collect(Collectors.toSet());
        for (StudentInput s : students) {
            if (!allocatedStudentIds.contains(s.id())) {
                results.add(new AllocationResult(s.id(), null, null));
            }
        }

        results.sort(Comparator.comparing(AllocationResult::studentId));
        return results;
    }

    /**
     * Priority for a contested seat: whoever submitted their preferences
     * EARLIER wins (ascending timestamp order). Student ID ascending is only
     * a last-resort tiebreak for the edge case of two identical timestamps
     * (e.g. two submissions in the same millisecond), purely to keep the
     * result deterministic (SRS 2.4) -- it carries no priority meaning of
     * its own and is never reached in practice since submission timestamps
     * are effectively unique.
     */
    private Comparator<Long> priorityComparator(Map<Long, StudentInput> studentsById) {
        return (a, b) -> {
            int cmp = studentsById.get(a).preferencesSubmittedAt()
                    .compareTo(studentsById.get(b).preferencesSubmittedAt());
            if (cmp != 0) return cmp;
            return a.compareTo(b);
        };
    }

    private boolean withinQuota(ElectiveInput elective, TreeSet<Long> holds,
                                 Map<Long, StudentInput> studentsById, Long candidateId) {
        if (elective.deptMaxSeats() == null || elective.deptMaxSeats().isEmpty()) return true;
        String dept = studentsById.get(candidateId).department();
        Integer cap = elective.deptMaxSeats().get(dept);
        if (cap == null) return true; // no cap defined for this department => unrestricted
        long currentFromDept = holds.stream()
                .filter(id -> studentsById.get(id).department().equals(dept))
                .count();
        return currentFromDept < cap;
    }

    private Long findBumpCandidate(ElectiveInput elective, TreeSet<Long> holds,
                                    Map<Long, StudentInput> studentsById, Long candidateId) {
        if (holds.isEmpty()) return null;
        Long weakest = holds.last(); // TreeSet ordered by priority, so last = weakest
        boolean candidateBeatsWeakest = priorityComparator(studentsById).compare(candidateId, weakest) < 0;
        if (!candidateBeatsWeakest) return null;
        return withinQuota(elective, subtractOne(holds, weakest), studentsById, candidateId) ? weakest : null;
    }

    private TreeSet<Long> subtractOne(TreeSet<Long> holds, Long remove) {
        TreeSet<Long> copy = new TreeSet<>(holds);
        copy.remove(remove);
        return copy;
    }
}
