export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface DashboardStats {
  totalStudents: number;
  activeClearanceRequests: number;
  clearedRequests: number;
  rejectedRequests: number;
  pendingWorkflowTasks: number;
  certificatesIssued: number;
}

export interface ClearanceReportItem {
  requestId: string;
  registrationNumber: string;
  studentName: string;
  cohortName: string;
  currentState: string;
  progress: number;
  status: string;
  requestDate: string;
  completedDate: string | null;
}

export interface DepartmentPerformance {
  departmentId: string;
  departmentName: string;
  approvedCount: number;
  rejectedCount: number;
  pendingCount: number;
}

export interface FinanceSummary {
  studentsWithOutstandingBalance: number;
  totalOutstandingBalance: number;
}

export interface AuditModuleCount {
  module: string;
  count: number;
}

export interface AuditSummary {
  totalEvents: number;
  eventsLast24Hours: number;
  eventsByModule: AuditModuleCount[];
}

export interface ClearanceReportFilters {
  status?: string;
  cohortId?: string;
  startDate?: string;
  endDate?: string;
  page?: number;
  size?: number;
  sort?: string;
}
