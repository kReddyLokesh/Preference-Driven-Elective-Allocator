package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.dashboard.AdminDashboardResponse;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.enums.OfferStatus;
import com.eaoptimizer.backend.enums.Role;
import com.eaoptimizer.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** FR-18: admin-facing summary dashboard across all electives and the current allocation state. */
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final ElectiveRepository electiveRepository;
    private final UserRepository userRepository;
    private final AllocationRunRepository allocationRunRepository;
    private final AllocationRepository allocationRepository;
    private final ReallocationOfferRepository offerRepository;

    public AdminDashboardResponse getDashboard() {
        List<Elective> electives = electiveRepository.findAll();
        int totalStudentsRegistered = userRepository.findByRole(Role.STUDENT).size();

        Optional<AllocationRun> activeRun = allocationRunRepository.findByActiveTrue();

        if (activeRun.isEmpty()) {
            List<AdminDashboardResponse.ElectiveStatus> statuses = electives.stream()
                    .map(e -> new AdminDashboardResponse.ElectiveStatus(
                            e.getId(), e.getTitle(), e.getCourseCode(), e.getDepartment(),
                            e.getSemester(), e.getElectiveType(), e.getOeSet(),
                            e.getCapacity(), 0, 0.0, 0
                    ))
                    .toList();
            return new AdminDashboardResponse(false, electives.size(), totalStudentsRegistered, 0, 0, 0, statuses);
        }

        AllocationRun run = activeRun.get();

        int totalAllocated = allocationRepository.findByRunAndStatus(run, AllocationStatus.ALLOCATED).size();
        int totalWaitlisted = allocationRepository.findByRunAndStatus(run, AllocationStatus.WAITLISTED).size();

        List<AdminDashboardResponse.ElectiveStatus> statuses = electives.stream()
                .map(e -> {
                    int filled = (int) allocationRepository.countByRunAndElectiveAndStatus(run, e, AllocationStatus.ALLOCATED);
                    double fillRate = e.getCapacity() == 0 ? 0.0 : (filled * 100.0) / e.getCapacity();
                    int pendingDrops = (int) offerRepository.findByElective(e).stream()
                            .filter(o -> o.getStatus() == OfferStatus.PENDING)
                            .count();
                    return new AdminDashboardResponse.ElectiveStatus(
                            e.getId(), e.getTitle(), e.getCourseCode(), e.getDepartment(),
                            e.getSemester(), e.getElectiveType(), e.getOeSet(),
                            e.getCapacity(), filled, fillRate, pendingDrops
                    );
                })
                .toList();

        int pendingOffers = statuses.stream().mapToInt(AdminDashboardResponse.ElectiveStatus::pendingDrops).sum();

        return new AdminDashboardResponse(
                true, electives.size(), totalStudentsRegistered,
                totalAllocated, totalWaitlisted, pendingOffers, statuses
        );
    }
}
