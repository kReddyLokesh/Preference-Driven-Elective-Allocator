package com.eaoptimizer.backend.service.engine;

import com.eaoptimizer.backend.service.engine.EngineTypes.AllocationResult;
import com.eaoptimizer.backend.service.engine.EngineTypes.ElectiveInput;
import com.eaoptimizer.backend.service.engine.EngineTypes.StudentInput;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies AllocationEngine's priority + availability based matching.
 * No prerequisites, no CGPA -- all electives are open to all students.
 * Tiebreak on contested seats is earlier submission timestamp.
 */
class AllocationEngineTest {

    private final AllocationEngine engine = new AllocationEngine();
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 9, 0);

    @Test
    void earlierSubmitterWinsContestedSeatAndLaterSubmitterGetsSecondChoice() {
        var e1 = new ElectiveInput(1L, 1, null);
        var e2 = new ElectiveInput(2L, 1, null);
        var electives = Map.of(1L, e1, 2L, e2);

        var s1 = new StudentInput(1L, "CSE", List.of(1L, 2L), T0);
        var s2 = new StudentInput(2L, "CSE", List.of(1L, 2L), T0.plusMinutes(5));

        var results = engine.run(List.of(s1, s2), electives);
        var byStudent = results.stream().collect(Collectors.toMap(AllocationResult::studentId, r -> r));

        assertEquals(1L, byStudent.get(1L).electiveId());
        assertEquals(1, byStudent.get(1L).rankReceived());
        assertEquals(2L, byStudent.get(2L).electiveId());
        assertEquals(2, byStudent.get(2L).rankReceived());
    }

    @Test
    void flippingTimestampsFlipsTheWinner() {
        var e1 = new ElectiveInput(1L, 1, null);
        var e2 = new ElectiveInput(2L, 1, null);
        var electives = Map.of(1L, e1, 2L, e2);

        var s1 = new StudentInput(1L, "CSE", List.of(1L, 2L), T0.plusMinutes(5));
        var s2 = new StudentInput(2L, "CSE", List.of(1L, 2L), T0);

        var results = engine.run(List.of(s1, s2), electives);
        var byStudent = results.stream().collect(Collectors.toMap(AllocationResult::studentId, r -> r));

        assertEquals(1L, byStudent.get(2L).electiveId(), "S2 now submitted earlier, so S2 should win E1");
        assertEquals(2L, byStudent.get(1L).electiveId(), "S1 now submitted later, so S1 should be bumped to E2");
    }

    @Test
    void capacityIsNeverExceededAndEarliestSubmittersWin() {
        var e1 = new ElectiveInput(1L, 2, null);
        var electives = Map.of(1L, e1);

        List<StudentInput> students = new ArrayList<>();
        for (long i = 1; i <= 5; i++) {
            students.add(new StudentInput(i, "CSE", List.of(1L), T0.plusMinutes(i)));
        }
        var results = engine.run(students, electives);

        long allocatedCount = results.stream().filter(r -> r.electiveId() != null).count();
        assertEquals(2, allocatedCount);

        var allocatedIds = results.stream()
                .filter(r -> r.electiveId() != null)
                .map(AllocationResult::studentId)
                .collect(Collectors.toSet());
        assertEquals(Set.of(1L, 2L), allocatedIds, "the two EARLIEST submitters should win");
    }

    @Test
    void departmentQuotaCapsSeatsRegardlessOfSubmissionOrder() {
        var e1 = new ElectiveInput(1L, 3, Map.of("ECE", 1));
        var electives = Map.of(1L, e1);

        var s1 = new StudentInput(1L, "ECE", List.of(1L), T0);
        var s2 = new StudentInput(2L, "ECE", List.of(1L), T0.plusMinutes(1));
        var s3 = new StudentInput(3L, "CSE", List.of(1L), T0.plusMinutes(2));
        var s4 = new StudentInput(4L, "CSE", List.of(1L), T0.plusMinutes(3));

        var results = engine.run(List.of(s1, s2, s3, s4), electives);

        long eceAllocated = results.stream()
                .filter(r -> r.electiveId() != null && (r.studentId() == 1L || r.studentId() == 2L))
                .count();
        assertEquals(1, eceAllocated, "ECE quota should cap at 1 seat");

        boolean s1Allocated = results.stream().anyMatch(r -> r.studentId() == 1L && r.electiveId() != null);
        assertTrue(s1Allocated, "Earliest ECE submitter (S1) should win the ECE quota seat");

        long totalAllocated = results.stream().filter(r -> r.electiveId() != null).count();
        assertEquals(3, totalAllocated, "CSE students should fill remaining general seats");
    }

    @Test
    void identicalInputProducesIdenticalOutputAcrossRuns() {
        var e1 = new ElectiveInput(1L, 2, null);
        var e2 = new ElectiveInput(2L, 2, null);
        var e3 = new ElectiveInput(3L, 2, null);
        var electives = Map.of(1L, e1, 2L, e2, 3L, e3);

        List<StudentInput> students = new ArrayList<>();
        for (long i = 1; i <= 6; i++) {
            students.add(new StudentInput(i, "CSE", List.of(1L, 2L, 3L), T0.plusMinutes(i)));
        }

        var run1 = engine.run(students, electives);
        var run2 = engine.run(students, electives);
        assertEquals(run1, run2, "Identical input must produce identical output (determinism)");
    }

    @Test
    void waitlistedStudentsAreExplicitlyReturnedWithNullElective() {
        var e1 = new ElectiveInput(1L, 1, null);
        var electives = Map.of(1L, e1);

        var s1 = new StudentInput(1L, "CSE", List.of(1L), T0);
        var s2 = new StudentInput(2L, "CSE", List.of(1L), T0.plusMinutes(1));

        var results = engine.run(List.of(s1, s2), electives);

        assertEquals(2, results.size(), "Both students should appear in results");
        var byStudent = results.stream().collect(Collectors.toMap(AllocationResult::studentId, r -> r));
        assertNotNull(byStudent.get(1L).electiveId(), "Earlier submitter should be allocated");
        assertNull(byStudent.get(2L).electiveId(), "Later submitter should be waitlisted");
        assertNull(byStudent.get(2L).rankReceived(), "Waitlisted student should have null rankReceived");
    }

    @Test
    void identicalTimestampsFallBackToStudentIdDeterministically() {
        var e1 = new ElectiveInput(1L, 1, null);
        var electives = Map.of(1L, e1);

        var s1 = new StudentInput(5L, "CSE", List.of(1L), T0);
        var s2 = new StudentInput(3L, "CSE", List.of(1L), T0);

        var results = engine.run(List.of(s1, s2), electives);
        var byStudent = results.stream().collect(Collectors.toMap(AllocationResult::studentId, r -> r));

        assertNotNull(byStudent.get(3L).electiveId(), "Lower student ID (3L) should win the identical-timestamp tiebreak");
        assertNull(byStudent.get(5L).electiveId());
    }

    @Test
    void multipleOeSetsAreAllocatedIndependently() {
        // OE-1: E1 (cap 1), OE-2: E2 (cap 1) -- students rank across both sets
        var e1 = new ElectiveInput(1L, 1, null);
        var e2 = new ElectiveInput(2L, 1, null);
        var electives = Map.of(1L, e1, 2L, e2);

        var s1 = new StudentInput(1L, "CSE", List.of(1L, 2L), T0);
        var s2 = new StudentInput(2L, "ECE", List.of(1L, 2L), T0.plusMinutes(5));

        var results = engine.run(List.of(s1, s2), electives);
        var byStudent = results.stream().collect(Collectors.toMap(AllocationResult::studentId, r -> r));

        assertEquals(1L, byStudent.get(1L).electiveId(), "S1 (earlier) gets first choice E1");
        assertEquals(2L, byStudent.get(2L).electiveId(), "S2 (later) falls to second choice E2");
        assertEquals(2, results.stream().filter(r -> r.electiveId() != null).count(), "Both students allocated");
    }
}
