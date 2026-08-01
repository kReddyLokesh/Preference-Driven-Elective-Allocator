package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.Allocation;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.enums.AllocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByRun(AllocationRun run);

    List<Allocation> findByRunAndElective(AllocationRun run, Elective elective);

    List<Allocation> findByRunAndStatus(AllocationRun run, AllocationStatus status);

    List<Allocation> findByRunAndStudent(AllocationRun run, User student);

    List<Allocation> findByStudent(User student);

    /** FR-17: finalized roster for a faculty member's elective -- only the currently-active run's ALLOCATED rows. */
    List<Allocation> findByElectiveAndStatusAndRunActiveTrue(Elective elective, AllocationStatus status);

    long countByRunAndElectiveAndStatus(AllocationRun run, Elective elective, AllocationStatus status);
}
