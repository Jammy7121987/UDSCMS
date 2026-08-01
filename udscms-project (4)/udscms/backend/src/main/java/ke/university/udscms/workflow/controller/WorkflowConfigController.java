package ke.university.udscms.workflow.controller;

import jakarta.validation.Valid;
import ke.university.udscms.workflow.dto.WorkflowDefinitionRequest;
import ke.university.udscms.workflow.dto.WorkflowDefinitionResponse;
import ke.university.udscms.workflow.dto.WorkflowStepRequest;
import ke.university.udscms.workflow.dto.WorkflowStepResponse;
import ke.university.udscms.workflow.service.WorkflowConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 10 — Workflow APIs (WF-001..WF-007).
 */
@RestController
public class WorkflowConfigController {

    private final WorkflowConfigService workflowConfigService;

    public WorkflowConfigController(WorkflowConfigService workflowConfigService) {
        this.workflowConfigService = workflowConfigService;
    }

    @GetMapping("/workflow-definitions")
    public ResponseEntity<List<WorkflowDefinitionResponse>> list() {
        return ResponseEntity.ok(workflowConfigService.list());
    }

    @GetMapping("/workflow-definitions/{workflowId}")
    public ResponseEntity<WorkflowDefinitionResponse> get(@PathVariable UUID workflowId) {
        return ResponseEntity.ok(workflowConfigService.getDefinitionResponse(workflowId));
    }

    @PostMapping("/workflow-definitions")
    public ResponseEntity<WorkflowDefinitionResponse> create(@Valid @RequestBody WorkflowDefinitionRequest request) {
        return ResponseEntity.status(201).body(workflowConfigService.createDraft(request));
    }

    @PostMapping("/workflow-definitions/{workflowId}/publish")
    public ResponseEntity<WorkflowDefinitionResponse> publish(@PathVariable UUID workflowId) {
        return ResponseEntity.ok(workflowConfigService.publish(workflowId));
    }

    @PostMapping("/workflow-definitions/{workflowId}/clone")
    public ResponseEntity<WorkflowDefinitionResponse> clone(@PathVariable UUID workflowId) {
        return ResponseEntity.status(201).body(workflowConfigService.cloneVersion(workflowId));
    }

    @GetMapping("/workflow-definitions/{workflowId}/steps")
    public ResponseEntity<List<WorkflowStepResponse>> steps(@PathVariable UUID workflowId) {
        return ResponseEntity.ok(workflowConfigService.getSteps(workflowId));
    }

    @PostMapping("/workflow-definitions/{workflowId}/steps")
    public ResponseEntity<WorkflowStepResponse> addStep(@PathVariable UUID workflowId, @Valid @RequestBody WorkflowStepRequest request) {
        return ResponseEntity.status(201).body(workflowConfigService.addStep(workflowId, request));
    }

    @PutMapping("/workflow-steps/{stepId}")
    public ResponseEntity<WorkflowStepResponse> updateStep(@PathVariable UUID stepId, @Valid @RequestBody WorkflowStepRequest request) {
        return ResponseEntity.ok(workflowConfigService.updateStep(stepId, request));
    }

    @DeleteMapping("/workflow-steps/{stepId}")
    public ResponseEntity<Void> deleteStep(@PathVariable UUID stepId) {
        workflowConfigService.deleteStep(stepId);
        return ResponseEntity.noContent().build();
    }
}
