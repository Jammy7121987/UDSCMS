export interface WorkflowTaskResponse {
  taskId: string;
  registrationNumber: string;
  studentName: string;
  programmeName: string;
  departmentName: string;
  status: string;
  assignedDate: string;
  slaHours: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
