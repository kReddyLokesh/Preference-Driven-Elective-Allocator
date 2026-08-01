package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ElectiveRepository extends JpaRepository<Elective, Long> {
    List<Elective> findByFaculty(User faculty);
}
