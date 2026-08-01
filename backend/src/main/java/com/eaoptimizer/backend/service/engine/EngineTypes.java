package com.eaoptimizer.backend.service.engine;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Plain data carriers for the allocation engine's input/output. Deliberately
 * NOT JPA entities: the engine (AllocationEngine) is a pure function from
 * these records to a result list, with zero Spring/Hibernate awareness. This
 * mirrors the standalone-tested prototype exactly, which is what lets us
 * trust the port -- the algorithm code itself doesn't change between the
 * plain-Java test harness and this service, only the adapters around it do.
 *
 * IMPORTANT: this engine is priority + availability based, NOT CGPA based.
 * When two students compete for the same seat, the one who submitted their
 * preferences earlier wins -- see StudentInput.preferencesSubmittedAt and
 * AllocationEngine.priorityComparator. CGPA is not read anywhere in this
 * package.
 */
public class EngineTypes {

    public record StudentInput(
            Long id,
            String department,
            List<Long> rankedElectiveIds,
            LocalDateTime preferencesSubmittedAt
    ) {
    }

    public record ElectiveInput(
            Long id,
            int capacity,
            Map<String, Integer> deptMaxSeats
    ) {
    }

    public record AllocationResult(
            Long studentId,
            Long electiveId, // null if waitlisted
            Integer rankReceived // null if waitlisted
    ) {
    }
}

