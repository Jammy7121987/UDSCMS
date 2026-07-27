package ke.university.udscms.clearance.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.clearance.dto.ClearanceStatusResponse;
import ke.university.udscms.clearance.dto.SubmitClearanceRequest;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.AuthorizationException;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.student.entity.ClearanceSession;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.student.repository.ClearanceSessionRepository;
import ke.university.udscms.student.repository.StudentRepository;
import ke.university.udscms.workflow.entity.WorkflowDefinition;
import ke.university.udscms.workflow.entity.WorkflowInstance;
import ke.university.udscms.workflow.entity.WorkflowTask;
import ke.university.udscms.workflow.repository.WorkflowDefinitionRepository;
import ke.university.udscms.workflow.repository.WorkflowInstanceRepository;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import ke.university.udscms.workflow.service.WorkflowEngineService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Clearance Module â€” student-facing clearance request lifecycle
 * (UDSCMS-003 Module C/D, UDSCMS-004 UC-007/UC-008/UC-009).
 */
@Service
public class ClearanceService {

    private static final String DEFAULT_WORKFLOW_NAME = "STANDARD_CLEARANCE";

    private final StudentRepository studentRepository;
    private final ClearanceSessionRepository sessionRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final WorkflowTaskRepository workflowTaskRepository;
    private final WorkflowEngineService workflowEngineService;
    private final AuditService auditService;

    public ClearanceService(StudentRepository studentRepository,
                             ClearanceSessionRepository sessionRepository,
                             ClearanceRequestRepository clearanceRequestRepository,
                             WorkflowDefinitionRepository workflowDefinitionRepository,
                             WorkflowInstanceRepository workflowInstanceRepository,
                             WorkflowTaskRepository workflowTaskRepository,
                             WorkflowEngineService workflowEngineService,
                             AuditService auditService) {
        this.studentRepository = studentRepository;
        this.sessionRepository = sessionRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowInstanceRepository = workflowInstanceRepository;
        this.workflowTaskRepository = workflowTaskRepository;
        this.workflowEngineService = workflowEngineService;
        this.auditService = auditService;
    }

    /** STD-001 Search Student: FR-015 auto-populate details from registration number. */
    public Student searchStudent(String registrationNumber) {
        return studentRepository.findByRegistrationNumberAndDeletedFalse(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("Student", registrationNumber));
    }

    /** UC-008 Submit Clearance Request. */
    @Transactional
    public ClearanceRequest submit(SubmitClearanceRequest request) {
        Student student = studentRepository.findByRegistrationNumberAndDeletedFalse(request.registrationNumber())
                .orElseThrow(() -> new ValidationException("Registration number does not exist (VR-001)."));

        assertRequesterIsThisStudent(student);

        // BR-001: Only students in an active (OPEN session) graduation cohort may submit.
        sessionRepository.findFirstByCohort_CohortIdAndStatus(student.getCohort().getCohortId(), "OPEN")
                .orElseThrow(() -> new BusinessRuleException("Clearance period has ended."));

        // BR-003: only one active clearance request per student per cohort.
        boolean hasActive = clearanceRequestRepository.existsByStudent_StudentIdAndCohort_CohortIdAndStatus(
                student.getStudentId(), student.getCohort().getCohortId(), "ACTIVE");
        if (hasActive) {
            throw new BusinessRuleException("You already have an active clearance request.");
        }

        WorkflowDefinition workflow = workflowDefinitionRepository
                .findFirstByWorkflowNameAndActiveTrue(DEFAULT_WORKFLOW_NAME)
                .orElseThrow(() -> new BusinessRuleException(
                        "No published workflow is configured. Contact the administrator."));

        ClearanceRequest clearanceRequest = new ClearanceRequest();
        clearanceRequest.setStudent(student);
        clearanceRequest.setCohort(student.getCohort());
        clearanceRequest.setWorkflow(workflow);
        clearanceRequest.setCurrentState("SUBMITTED");
        clearanceRequest.setStatus("ACTIVE");
        clearanceRequestRepository.save(clearanceRequest);

        workflowEngineService.startWorkflow(clearanceRequest);

        clearanceRequest.setCurrentState("DEPARTMENT_REVIEW");
        clearanceRequest.setProgress(10);
        clearanceRequestRepository.save(clearanceRequest);

        auditService.record("CLEARANCE", "CLEARANCE_SUBMITTED", "CLEARANCE_REQUEST", clearanceRequest.getRequestId());
        return clearanceRequest;
    }

    public ClearanceStatusResponse getStatus(UUID requestId) {
        ClearanceRequest request = clearanceRequestRepository.findById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("Clearance Request", requestId));

        List<ClearanceStatusResponse.TaskStatus> taskStatuses = workflowInstanceRepository
                .findByRequestId(requestId)
                .map(WorkflowInstance::getInstanceId)
                .map(workflowTaskRepository::findByInstance_InstanceId)
                .orElse(List.of())
                .stream()
                .map(t -> new ClearanceStatusResponse.TaskStatus(
                        t.getStep().getDepartment().getDepartmentName(), t.getStatus(), t.getRemarks()))
                .toList();

        Student student = request.getStudent();
        return new ClearanceStatusResponse(
                request.getRequestId(),
                student.getRegistrationNumber(),
                student.getFullName(),
                request.getCurrentState(),
                request.getProgress(),
                request.getStatus(),
                request.getRequestDate(),
                request.getCompletedDate(),
                taskStatuses
        );
    }

    public PageResponse<ClearanceRequest> myRequests(UUID studentId, Pageable pageable) {
        return PageResponse.from(clearanceRequestRepository.findByStudent(studentId, pageable));
    }

    private void assertRequesterIsThisStudent(Student student) {
        boolean isStudentRole = SecurityContextHolder.getContext().getAuthentication() != null &&
                SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
        if (isStudentRole) {
            UUID currentUserId = CurrentUser.getCurrentUserId();
            if (student.getUserId() == null || !student.getUserId().equals(currentUserId)) {
                throw new AuthorizationException("You may only submit a clearance request for your own account.");
            }
        }
    }
}
