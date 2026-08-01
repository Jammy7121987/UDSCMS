export interface WorkflowStep {
  stepId: string;
  departmentId: string;
  departmentName: string;
  stepName: string;
  sequenceNo: number;
  parallelGroup: number | null;
  required: boolean;
  slaHours: number;
}

export interface WorkflowDefinition {
  workflowId: string;
  workflowName: string;
  version: number;
  status: string;
  active: boolean;
  publishedDate: string | null;
  steps: WorkflowStep[];
}

export interface WorkflowDefinitionRequest {
  workflowName: string;
}
