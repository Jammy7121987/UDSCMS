import { apiClient } from '@/services/apiClient';
import {
  AuditSummary, ClearanceReportFilters, ClearanceReportItem, DashboardStats,
  DepartmentPerformance, FinanceSummary, PageResponse,
} from '@/types/reporting';

export function getDashboard() {
  return apiClient.get<DashboardStats>('/reports/dashboard').then((res) => res.data);
}

export function searchClearanceReport(filters: ClearanceReportFilters) {
  return apiClient
    .get<PageResponse<ClearanceReportItem>>('/reports/clearance', { params: filters })
    .then((res) => res.data);
}

export function getDepartmentPerformance() {
  return apiClient.get<DepartmentPerformance[]>('/reports/departments').then((res) => res.data);
}

export function getFinanceSummary() {
  return apiClient.get<FinanceSummary>('/reports/finance').then((res) => res.data);
}

export function getAuditSummary() {
  return apiClient.get<AuditSummary>('/reports/audit').then((res) => res.data);
}

export function exportDepartmentPerformance() {
  return apiClient
    .get('/reports/departments/export', { responseType: 'blob' })
    .then((res) => {
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'department-performance.xlsx');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    });
}

export const reportService = {
  getDashboard, searchClearanceReport, getDepartmentPerformance, getFinanceSummary, getAuditSummary, exportDepartmentPerformance,
};
export default reportService;
