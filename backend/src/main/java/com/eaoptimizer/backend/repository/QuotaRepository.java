package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.Quota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuotaRepository extends JpaRepository<Quota, Long> {
    List<Quota> findByElective(Elective elective);
    List<Quota> findByElectiveId(Long electiveId);

    void deleteByElective(Elective elective);
}
