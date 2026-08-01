package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * FR-20: query the audit log for a specific student or elective. AuditLog
 * deliberately has no direct FK to Elective/User beyond the generic
 * targetEntityType/targetEntityId pair (see entity javadoc), so these are
 * plain derived queries against those two columns rather than a join --
 * @Query isn't actually needed here, but the two most common lookups are
 * named explicitly so controllers don't have to know the "STUDENT"/"ELECTIVE"
 * string constants.
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByTargetEntityTypeAndTargetEntityIdOrderByTimestampDesc(
            String targetEntityType, String targetEntityId);

    List<AuditLog> findByActorIdOrderByTimestampDesc(Long actorId);

    @Query("SELECT a FROM AuditLog a WHERE a.timestamp BETWEEN :from AND :to ORDER BY a.timestamp DESC")
    List<AuditLog> findInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
