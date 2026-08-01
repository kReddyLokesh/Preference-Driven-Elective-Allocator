package com.eaoptimizer.backend.repository;

import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.ReallocationOffer;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.enums.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReallocationOfferRepository extends JpaRepository<ReallocationOffer, Long> {

    /** Used by the scheduled sweep (FR-15) to find offers past their deadline. */
    List<ReallocationOffer> findByStatusAndResponseDeadlineBefore(OfferStatus status, LocalDateTime cutoff);

    List<ReallocationOffer> findByStudentAndStatus(User student, OfferStatus status);

    Optional<ReallocationOffer> findByElectiveAndStudentAndStatus(Elective elective, User student, OfferStatus status);

    List<ReallocationOffer> findByElective(Elective elective);
}
