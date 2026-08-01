package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.elective.ElectiveRequest;
import com.eaoptimizer.backend.dto.elective.ElectiveResponse;
import com.eaoptimizer.backend.dto.elective.QuotaResponse;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.Elective;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.enums.Role;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.exception.ResourceNotFoundException;
import com.eaoptimizer.backend.repository.AllocationRepository;
import com.eaoptimizer.backend.repository.AllocationRunRepository;
import com.eaoptimizer.backend.repository.ElectiveRepository;
import com.eaoptimizer.backend.repository.QuotaRepository;
import com.eaoptimizer.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * FR-1, FR-5: elective listing and CRUD. FR-16: faculty assignment.
 *
 * OWNERSHIP MODEL: both ADMIN and FACULTY can publish electives.
 *   - ADMIN can create/edit/delete ANY elective, and may assign any FACULTY
 *     user as the instructor via facultyId.
 *   - FACULTY can create their own electives (auto-assigned to themselves
 *     as both creator and instructor) and may only edit/delete electives
 *     they themselves created. facultyId in the request is ignored for a
 *     FACULTY actor -- they can't assign someone else's elective to
 *     themselves or vice versa through this endpoint.
 * This mirrors Elective.createdBy vs Elective.faculty -- see that entity's
 * javadoc for why they're tracked separately.
 */
@Service
@RequiredArgsConstructor
public class ElectiveService {

    private final ElectiveRepository electiveRepository;
    private final QuotaRepository quotaRepository;
    private final UserRepository userRepository;
    private final AllocationRunRepository allocationRunRepository;
    private final AllocationRepository allocationRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public ElectiveResponse create(ElectiveRequest request, User actor) {
        User assignedFaculty = resolveFacultyForCreate(request, actor);

        Elective elective = Elective.builder()
                .title(request.title())
                .description(request.description())
                .department(request.department())
                .courseCode(request.courseCode())
                .oeSet(request.oeSet())
                .capacity(request.capacity())
                .faculty(assignedFaculty)
                .createdBy(actor)
                .electiveType(request.electiveType() != null ? request.electiveType() : "OE")
                .semester(request.semester() != null ? request.semester() : 5)
                .build();

        elective = electiveRepository.save(elective);

        auditLogService.log("ELECTIVE_CREATED", actor, "ELECTIVE", elective.getId().toString(),
                "courseCode=" + elective.getCourseCode() + ", oeSet=" + elective.getOeSet() + ", createdBy=" + actor.getRole());

        return toResponse(elective);
    }

    @Transactional
    public ElectiveResponse update(Long electiveId, ElectiveRequest request, User actor) {
        Elective elective = getOrThrow(electiveId);
        assertCanModify(elective, actor);

        if (actor.getRole() == Role.ADMIN && request.facultyId() != null) {
            elective.setFaculty(resolveFacultyById(request.facultyId()));
        }

        elective.setTitle(request.title());
        elective.setDescription(request.description());
        elective.setDepartment(request.department());
        elective.setCourseCode(request.courseCode());
        elective.setOeSet(request.oeSet());
        elective.setCapacity(request.capacity());
        elective.setElectiveType(request.electiveType() != null ? request.electiveType() : "OE");
        elective.setSemester(request.semester() != null ? request.semester() : 5);

        elective = electiveRepository.save(elective);

        auditLogService.log("ELECTIVE_UPDATED", actor, "ELECTIVE", elective.getId().toString(),
                "capacity=" + elective.getCapacity());

        return toResponse(elective);
    }

    @Transactional
    public void delete(Long electiveId, User actor) {
        Elective elective = getOrThrow(electiveId);
        assertCanModify(elective, actor);

        quotaRepository.deleteByElective(elective);
        electiveRepository.delete(elective);

        auditLogService.log("ELECTIVE_DELETED", actor, "ELECTIVE", electiveId.toString(), elective.getTitle());
    }

    /**
     * @Transactional here (and on getById) is load-bearing, not decorative:
     * toResponse() below calls elective.getFaculty().getName() to resolve a
     * LAZY-fetched association. Without an open Hibernate session spanning
     * both the findAll() query AND that later access, Hibernate throws
     * LazyInitializationException ("no Session") the moment it tries to
     * fetch faculty for any elective that has one assigned -- which surfaces
     * to the client as an opaque 500 with no detail (GlobalExceptionHandler
     * intentionally doesn't leak internals). If you see that 500 return
     * after removing this annotation, this is why.
     */
    @Transactional(readOnly = true)
    public List<ElectiveResponse> listAll() {
        return electiveRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ElectiveResponse getById(Long electiveId) {
        return toResponse(getOrThrow(electiveId));
    }

    public Elective getOrThrow(Long electiveId) {
        return electiveRepository.findById(electiveId)
                .orElseThrow(() -> new ResourceNotFoundException("Elective not found: " + electiveId));
    }

    /** ADMIN may modify any elective; FACULTY only their own (Elective.createdBy). */
    private void assertCanModify(Elective elective, User actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.FACULTY && elective.getCreatedBy().getId().equals(actor.getId())) {
            return;
        }
        throw new BusinessRuleException("You can only modify electives you created");
    }

    /**
     * On create: a FACULTY actor is auto-assigned as the instructor of their
     * own elective (facultyId in the request is ignored for them -- they
     * don't need to look up their own ID). An ADMIN actor may explicitly
     * assign any FACULTY user via facultyId, or leave it unassigned.
     */
    private User resolveFacultyForCreate(ElectiveRequest request, User actor) {
        if (actor.getRole() == Role.FACULTY) {
            return actor;
        }
        if (request.facultyId() != null) {
            return resolveFacultyById(request.facultyId());
        }
        return null;
    }

    private User resolveFacultyById(Long facultyId) {
        return userRepository.findById(facultyId)
                .filter(u -> u.getRole() == Role.FACULTY)
                .orElseThrow(() -> new BusinessRuleException("facultyId does not refer to a valid FACULTY user"));
    }

    private ElectiveResponse toResponse(Elective elective) {
        List<QuotaResponse> quotas = quotaRepository.findByElective(elective).stream()
                .map(q -> new QuotaResponse(q.getId(), q.getDepartment(), q.getMaxSeats(), q.getMaxPercentage()))
                .toList();

        int filled = computeSlotsFilled(elective);
        int remaining = Math.max(0, elective.getCapacity() - filled);

        return new ElectiveResponse(
                elective.getId(),
                elective.getTitle(),
                elective.getDescription(),
                elective.getDepartment(),
                elective.getCourseCode(),
                elective.getOeSet(),
                elective.getCapacity(),
                filled,
                remaining,
                elective.getFaculty() != null ? elective.getFaculty().getName() : null,
                quotas,
                elective.getElectiveType(),
                elective.getSemester()
        );
    }

    /**
     * "No. of slots available dynamically" -- computed live from the
     * currently-active FINAL allocation run, if one exists. Before any
     * allocation has been run, every elective shows 0 filled / full
     * capacity remaining, which is the correct state: nothing has been
     * decided yet, so nothing is filled.
     */
    private int computeSlotsFilled(Elective elective) {
        return allocationRunRepository.findByActiveTrue()
                .map(run -> (int) allocationRepository.countByRunAndElectiveAndStatus(
                        run, elective, AllocationStatus.ALLOCATED))
                .orElse(0);
    }
}
