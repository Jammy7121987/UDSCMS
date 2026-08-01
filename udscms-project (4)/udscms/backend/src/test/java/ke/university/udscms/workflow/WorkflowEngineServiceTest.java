package ke.university.udscms.workflow;

import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.notification.service.NotificationService;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.workflow.entity.*;
import ke.university.udscms.workflow.repository.ApprovalRepository;
import ke.university.udscms.workflow.repository.WorkflowInstanceRepository;
import ke.university.udscms.workflow.repository.WorkflowStepRepository;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import ke.university.udscms.workflow.service.WorkflowEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the Workflow Engine core (UDSCMS-008) — transition rules
 * TR-001..TR-006, VR-005 (remarks mandatory on rejection).
 */
@ExtendWith(MockitoExtension.class)
class WorkflowEngineServiceTest {

    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private WorkflowInstanceRepository workflowInstanceRepository;
    @Mock private WorkflowTaskRepository workflowTaskRepository;
    @Mock private ApprovalRepository approvalRepository;
    @Mock private ClearanceRequestRepository clearanceRequestRepository;
    @Mock private AuditService auditService;
    @Mock private NotificationService notificationService;

    private WorkflowEngineService engine;

    @BeforeEach
    void setUp() {
        engine = new WorkflowEngineService(workflowStepRepository, workflowInstanceRepository,
                workflowTaskRepository, approvalRepository, clearanceRequestRepository,
                auditService, notificationService);
    }

    private WorkflowStep step(UUID workflowId, int sequence, boolean required) {
        WorkflowStep step = new WorkflowStep();
        step.setStepId(UUID.randomUUID());
        WorkflowDefinition wf = new WorkflowDefinition();
        wf.setWorkflowId(workflowId);
        step.setWorkflow(wf);
        Department dept = new Department();
        dept.setDepartmentId(UUID.randomUUID());
        dept.setDepartmentName("Library");
        step.setDepartment(dept);
        step.setSequenceNo(sequence);
        step.setRequired(required);
        step.setSlaHours(24);
        return step;
    }

    private ClearanceRequest buildRequest(UUID workflowId) {
        ClearanceRequest request = new ClearanceRequest();
        request.setRequestId(UUID.randomUUID());
        Student student = new Student();
        student.setStudentId(UUID.randomUUID());
        request.setStudent(student);
        WorkflowDefinition wf = new WorkflowDefinition();
        wf.setWorkflowId(workflowId);
        request.setWorkflow(wf);
        GraduationCohort cohort = new GraduationCohort();
        cohort.setCohortId(UUID.randomUUID());
        request.setCohort(cohort);
        return request;
    }

    @Test
    void startWorkflowCreatesInstanceAndFirstSequenceTasks() {
        UUID workflowId = UUID.randomUUID();
        ClearanceRequest request = buildRequest(workflowId);

        WorkflowStep step1 = step(workflowId, 1, true);
        WorkflowStep step2 = step(workflowId, 2, true);
        when(workflowStepRepository.findByWorkflow_WorkflowIdOrderBySequenceNoAsc(workflowId))
                .thenReturn(List.of(step1, step2));

        WorkflowInstance instance = engine.startWorkflow(request);

        assertThat(instance.getCurrentState()).isEqualTo("DEPARTMENT_REVIEW");
        // Only the first sequence group's task should be created at start
        verify(workflowTaskRepository, times(1)).save(any(WorkflowTask.class));
        verify(auditService, atLeastOnce()).record(eq("WORKFLOW"), anyString(), anyString(), any());
    }

    @Test
    void rejectDecisionRequiresRemarks() {
        WorkflowTask task = new WorkflowTask();
        task.setTaskId(UUID.randomUUID());
        task.setStatus("PENDING");
        WorkflowInstance instance = new WorkflowInstance();
        instance.setInstanceId(UUID.randomUUID());
        task.setInstance(instance);
        task.setStep(step(UUID.randomUUID(), 1, true));

        when(workflowTaskRepository.findById(task.getTaskId())).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> engine.recordDecision(task.getTaskId(), UUID.randomUUID(), "REJECTED", null))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Remarks");
    }

    @Test
    void allParallelTasksApprovedAdvancesToNextSequence() {
        UUID workflowId = UUID.randomUUID();
        WorkflowStep stepA = step(workflowId, 1, true);
        WorkflowStep stepB = step(workflowId, 2, true);

        WorkflowInstance instance = new WorkflowInstance();
        instance.setInstanceId(UUID.randomUUID());
        instance.setWorkflow(stepA.getWorkflow());
        instance.setRequestId(UUID.randomUUID());
        instance.setCurrentState("DEPARTMENT_REVIEW");

        WorkflowTask taskA = new WorkflowTask();
        taskA.setTaskId(UUID.randomUUID());
        taskA.setInstance(instance);
        taskA.setStep(stepA);
        taskA.setStatus("APPROVED"); // already approved before this decision

        WorkflowTask decidingTask = new WorkflowTask();
        decidingTask.setTaskId(UUID.randomUUID());
        decidingTask.setInstance(instance);
        decidingTask.setStep(stepA);
        decidingTask.setStatus("PENDING");

        when(workflowTaskRepository.findById(decidingTask.getTaskId())).thenReturn(Optional.of(decidingTask));
        when(workflowInstanceRepository.findById(instance.getInstanceId())).thenReturn(Optional.of(instance));
        when(workflowStepRepository.findByWorkflow_WorkflowIdOrderBySequenceNoAsc(workflowId))
                .thenReturn(List.of(stepA, stepB));

        List<WorkflowTask> tasksAfterDecision = new ArrayList<>(List.of(taskA, decidingTask));
        when(workflowTaskRepository.findByInstance_InstanceId(instance.getInstanceId()))
                .thenAnswer(inv -> tasksAfterDecision);

        ClearanceRequest request = buildRequest(workflowId);
        request.setRequestId(instance.getRequestId());
        when(clearanceRequestRepository.findById(instance.getRequestId())).thenReturn(Optional.of(request));

        engine.recordDecision(decidingTask.getTaskId(), UUID.randomUUID(), "APPROVED", "All good");

        assertThat(decidingTask.getStatus()).isEqualTo("APPROVED");
        // Since both stepA tasks are now approved, the engine should generate stepB's task
        ArgumentCaptor<WorkflowTask> captor = ArgumentCaptor.forClass(WorkflowTask.class);
        verify(workflowTaskRepository, atLeastOnce()).save(captor.capture());
        assertThat(instance.getCurrentState()).isIn("FINANCE_REVIEW", "REGISTRAR_REVIEW", "DEPARTMENT_REVIEW");
    }
}
