package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.elective.QuotaRequest;
import com.eaoptimizer.backend.dto.elective.QuotaResponse;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.Quota;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.repository.QuotaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * FR-6: department-level quotas per elective. FR-7: validates internal
 * consistency -- specifically, that percentage-based quotas for one
 * elective never sum past 100%, and that a seat-based quota never exceeds
 * the elective's own capacity. Absolute (maxSeats) and percentage
 * (maxPercentage) quotas are validated in their own groups since they're
 * different units; mixing both kinds for the same elective is allowed
 * (e.g. "CSE: max 5 seats" + "ECE: max 20%"), but each group's own total
 * must independently make sense.
 */
@Service
@RequiredArgsConstructor
public class QuotaService {

    private final QuotaRepository quotaRepository;
    private final ElectiveService electiveService;
    private final AuditLogService auditLogService;

    @Transactional
    public List<QuotaResponse> setQuotas(Long electiveId, List<QuotaRequest> requests, User actor) {
        Elective elective = electiveService.getOrThrow(electiveId);

        validateConsistency(elective, requests);

        // Replace wholesale rather than diffing individual rows: quota sets
        // are small (one per department at most) and admins configure them
        // as a complete set via the frontend form, so "replace all" matches
        // how the data actually arrives and avoids partial-update bugs.
        quotaRepository.deleteByElective(elective);

        List<Quota> saved = requests.stream()
                .map(r -> Quota.builder()
                        .elective(elective)
                        .department(r.department())
                        .maxSeats(r.maxSeats())
                        .maxPercentage(r.maxPercentage())
                        .build())
                .map(quotaRepository::save)
                .toList();

        auditLogService.log("QUOTAS_SET", actor, "ELECTIVE", electiveId.toString(),
                requests.size() + " department quota(s) configured");

        return saved.stream()
                .map(q -> new QuotaResponse(q.getId(), q.getDepartment(), q.getMaxSeats(), q.getMaxPercentage()))
                .toList();
    }

    private void validateConsistency(Elective elective, List<QuotaRequest> requests) {
        int totalPercentage = requests.stream()
                .filter(r -> r.maxPercentage() != null)
                .mapToInt(QuotaRequest::maxPercentage)
                .sum();
        if (totalPercentage > 100) {
            throw new BusinessRuleException(
                    "Total percentage-based quotas (" + totalPercentage + "%) exceed 100% for this elective");
        }

        int totalSeats = requests.stream()
                .filter(r -> r.maxSeats() != null)
                .mapToInt(QuotaRequest::maxSeats)
                .sum();
        if (totalSeats > elective.getCapacity()) {
            throw new BusinessRuleException(
                    "Total seat-based quotas (" + totalSeats + ") exceed the elective's capacity (" + elective.getCapacity() + ")");
        }

        long distinctDepartments = requests.stream().map(QuotaRequest::department).distinct().count();
        if (distinctDepartments != requests.size()) {
            throw new BusinessRuleException("Duplicate department entries are not allowed in a single quota set");
        }
    }

    public List<QuotaResponse> getQuotas(Long electiveId) {
        Elective elective = electiveService.getOrThrow(electiveId);
        return quotaRepository.findByElective(elective).stream()
                .map(q -> new QuotaResponse(q.getId(), q.getDepartment(), q.getMaxSeats(), q.getMaxPercentage()))
                .toList();
    }
}
