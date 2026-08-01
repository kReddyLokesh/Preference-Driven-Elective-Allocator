package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.AllocationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AllocationRunRepository extends JpaRepository<AllocationRun, Long> {

    /** The single currently-active FINAL run, if one has been finalized. See AllocationRun.active javadoc. */
    Optional<AllocationRun> findByActiveTrue();

    List<AllocationRun> findAllByOrderByTimestampDesc();
}
