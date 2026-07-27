package ke.university.udscms.student.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.student.dto.CohortRequest;
import ke.university.udscms.student.entity.ClearanceSession;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.repository.ClearanceSessionRepository;
import ke.university.udscms.student.repository.GraduationCohortRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Registrar Module â€” Graduation Cohorts and Clearance Sessions.
 * FR-007 Create Graduation Cohort, FR-008 Create Clearance Session,
 * FR-009 Open/Close Clearance Session (UC-003, UC-004).
 */
@Service
public class GraduationCohortService {

    private final GraduationCohortRepository cohortRepository;
    private final ClearanceSessionRepository sessionRepository;
    private final AuditService auditService;

    public GraduationCohortService(GraduationCohortRepository cohortRepository,
                                    ClearanceSessionRepository sessionRepository,
                                    AuditService auditService) {
        this.cohortRepository = cohortRepository;
        this.sessionRepository = sessionRepository;
        this.auditService = auditService;
    }

    @Transactional
    public GraduationCohort createCohort(CohortRequest request) {
        GraduationCohort cohort = new GraduationCohort();
        cohort.setAcademicYear(request.academicYear());
        cohort.setGraduationName(request.graduationName());
        cohort.setGraduationDate(request.graduationDate());
        cohort.setClearanceOpenDate(request.clearanceOpenDate());
        cohort.setClearanceCloseDate(request.clearanceCloseDate());
        cohort.setStatus("DRAFT");
        cohortRepository.save(cohort);

        auditService.record("GRADUATION", "COHORT_CREATED", "GRADUATION_COHORT", cohort.getCohortId());
        return cohort;
    }

    @Transactional
    public GraduationCohort updateCohort(UUID cohortId, CohortRequest request) {
        GraduationCohort cohort = getCohort(cohortId);
        cohort.setAcademicYear(request.academicYear());
        cohort.setGraduationName(request.graduationName());
        cohort.setGraduationDate(request.graduationDate());
        cohort.setClearanceOpenDate(request.clearanceOpenDate());
        cohort.setClearanceCloseDate(request.clearanceCloseDate());
        cohortRepository.save(cohort);

        auditService.record("GRADUATION", "COHORT_UPDATED", "GRADUATION_COHORT", cohortId);
        return cohort;
    }

    public List<GraduationCohort> listCohorts() {
        return cohortRepository.findAll();
    }

    public GraduationCohort getCohort(UUID cohortId) {
        return cohortRepository.findById(cohortId)
                .orElseThrow(() -> new EntityNotFoundException("Graduation Cohort", cohortId));
    }

    @Transactional
    public ClearanceSession openSession(UUID cohortId) {
        GraduationCohort cohort = getCohort(cohortId);

        sessionRepository.findFirstByCohort_CohortIdAndStatus(cohortId, "OPEN")
                .ifPresent(s -> {
                    throw new BusinessRuleException("A clearance session is already open for this cohort.");
                });

        ClearanceSession session = new ClearanceSession();
        session.setCohort(cohort);
        session.setOpenDate(LocalDateTime.now());
        session.setStatus("OPEN");
        sessionRepository.save(session);

        cohort.setStatus("OPEN");
        cohortRepository.save(cohort);

        auditService.record("GRADUATION", "SESSION_OPENED", "CLEARANCE_SESSION", session.getSessionId());
        return session;
    }

    @Transactional
    public ClearanceSession closeSession(UUID sessionId) {
        ClearanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("Clearance Session", sessionId));
        session.setStatus("CLOSED");
        session.setCloseDate(LocalDateTime.now());
        sessionRepository.save(session);

        GraduationCohort cohort = session.getCohort();
        cohort.setStatus("CLOSED");
        cohortRepository.save(cohort);

        auditService.record("GRADUATION", "SESSION_CLOSED", "CLEARANCE_SESSION", sessionId);
        return session;
    }
}
