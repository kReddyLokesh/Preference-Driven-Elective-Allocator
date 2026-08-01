package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.allocation.StudentAllocationStatusResponse;
import com.eaoptimizer.backend.entity.Allocation;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.repository.AllocationRepository;
import com.eaoptimizer.backend.repository.AllocationRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** FR-21: a student's view of their own current allocation outcome. */
@Service
@RequiredArgsConstructor
public class StudentDashboardService {

    private final AllocationRunRepository allocationRunRepository;
    private final AllocationRepository allocationRepository;

    @Value("${app.drop.window-hours}")
    private long dropWindowHours;

    @Transactional(readOnly = true)
    public StudentAllocationStatusResponse getMyStatus(User student) {
        Optional<AllocationRun> activeRun = allocationRunRepository.findByActiveTrue();
        if (activeRun.isEmpty()) {
            return new StudentAllocationStatusResponse(false, List.of());
        }

        List<Allocation> allocations = allocationRepository.findByRunAndStudent(activeRun.get(), student);
        if (allocations.isEmpty()) {
            return new StudentAllocationStatusResponse(false, List.of());
        }

        AllocationRun run = activeRun.get();
        List<StudentAllocationStatusResponse.AllocationItem> items = allocations.stream()
                .map(a -> {
                    boolean canDrop = a.getStatus() == AllocationStatus.ALLOCATED
                            && LocalDateTime.now().isBefore(run.getTimestamp().plusHours(dropWindowHours));
                    return new StudentAllocationStatusResponse.AllocationItem(
                            a.getElective() != null ? a.getElective().getId() : null,
                            a.getElective() != null ? a.getElective().getTitle() : null,
                            a.getRankReceived(),
                            a.getStatus().name(),
                            canDrop,
                            a.getOeSet()
                    );
                })
                .toList();

        return new StudentAllocationStatusResponse(true, items);
    }
}
