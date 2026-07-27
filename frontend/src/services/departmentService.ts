import { apiClient } from '@/services/apiClient';
import { PageResponse, WorkflowTaskResponse } from '@/types/workflows';

/**
 * Department Module API service (UDSCMS-009 Section 7 — DEP-001..DEP-006).
 * Isolated from other module services to prevent coupling (UDSCMS-012
 * Section 13: "Each service is isolated to prevent coupling between
 * modules"). Backed by ke.university.udscms.department.controller.DepartmentController.
 */

export interface TaskDecisionPayload {
  remarks?: string;
}

export interface BulkTaskPayload {
  taskIds: string[];
  remarks?: string;
}

const BASE_PATH = '/department';

/** DEP-001 Pending Tasks (SCR-005 Department Dashboard). */
export function getPendingTasks(page = 0, size = 50) {
  return apiClient
    .get<PageResponse<WorkflowTaskResponse>>(`${BASE_PATH}/tasks`, { params: { page, size } })
    .then((res) => res.data);
}

/** DEP-002 Task Details (SCR-006 Department Review). */
export function getTask(taskId: string) {
  return apiClient
    .get<WorkflowTaskResponse>(`${BASE_PATH}/tasks/${taskId}`)
    .then((res) => res.data);
}

/** DEP-003 Approve. */
export function approveTask(taskId: string, payload: TaskDecisionPayload = {}) {
  return apiClient.post<void>(`${BASE_PATH}/tasks/${taskId}/approve`, payload);
}

/** DEP-004 Reject (remarks mandatory per VR-005 — enforced server-side). */
export function rejectTask(taskId: string, payload: TaskDecisionPayload) {
  return apiClient.post<void>(`${BASE_PATH}/tasks/${taskId}/reject`, payload);
}

/** DEP-005 Bulk Approval (FR-037/FR-039). */
export function bulkApproveTasks(payload: BulkTaskPayload) {
  return apiClient.post<string[]>(`${BASE_PATH}/tasks/bulk-approve`, payload);
}

/** DEP-006 Bulk Reject (FR-038). */
export function bulkRejectTasks(payload: BulkTaskPayload) {
  return apiClient.post<string[]>(`${BASE_PATH}/tasks/bulk-reject`, payload);
}

export const departmentService = {
  getPendingTasks,
  getTask,
  approveTask,
  rejectTask,
  bulkApproveTasks,
  bulkRejectTasks,
};

export default departmentService;
