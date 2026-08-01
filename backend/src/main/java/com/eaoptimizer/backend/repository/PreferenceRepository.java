package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.Preference;
import com.eaoptimizer.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PreferenceRepository extends JpaRepository<Preference, Long> {

    /** Ordered so callers get the ranked list directly without re-sorting. */
    List<Preference> findByStudentOrderByRankAsc(User student);

    List<Preference> findByStudentId(Long studentId);

    void deleteByStudent(User student);

    boolean existsByStudent(User student);
}
