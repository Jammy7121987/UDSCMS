import { apiClient } from '@/services/apiClient';
import { WorkflowDefinition, WorkflowDefinitionRequest, WorkflowStep } from '@/types/workflowConfig';

const BASE_PATH = '/workflow-definitions';

export function listWorkflowDefinitions() {
  return apiClient.get<WorkflowDefinition[]>(BASE_PATH).then((res) => res.data);
}

export function getWorkflowDefinition(id: string) {
  return apiClient.get<WorkflowDefinition>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createDraft(request: WorkflowDefinitionRequest) {
  return apiClient.post<WorkflowDefinition>(BASE_PATH, request).then((res) => res.data);
}

export function publishWorkflow(id: string) {
  return apiClient.post<WorkflowDefinition>(`${BASE_PATH}/${id}/publish`).then((res) => res.data);
}

export function cloneWorkflow(id: string) {
  return apiClient.post<WorkflowDefinition>(`${BASE_PATH}/${id}/clone`).then((res) => res.data);
}

export function getSteps(workflowId: string) {
  return apiClient.get<WorkflowStep[]>(`${BASE_PATH}/${workflowId}/steps`).then((res) => res.data);
}

export const workflowConfigService = {
  listWorkflowDefinitions, getWorkflowDefinition, createDraft, publishWorkflow, cloneWorkflow, getSteps,
};
export default workflowConfigService;
