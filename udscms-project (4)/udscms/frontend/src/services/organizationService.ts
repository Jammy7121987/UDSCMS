import { apiClient } from '@/services/apiClient';
import {
  DepartmentRequest, DepartmentResponse, PageResponse, SchoolRequest, SchoolResponse,
} from '@/types/administration';

export function listSchools() {
  return apiClient.get<SchoolResponse[]>('/schools').then((res) => res.data);
}

export function searchSchools(search: string | undefined, page = 0, size = 20, sort?: string) {
  return apiClient
    .get<PageResponse<SchoolResponse>>('/schools/search', { params: { search, page, size, sort } })
    .then((res) => res.data);
}

export function getSchool(id: string) {
  return apiClient.get<SchoolResponse>(`/schools/${id}`).then((res) => res.data);
}

export function createSchool(request: SchoolRequest) {
  return apiClient.post<SchoolResponse>('/schools', request).then((res) => res.data);
}

export function updateSchool(id: string, request: SchoolRequest) {
  return apiClient.put<SchoolResponse>(`/schools/${id}`, request).then((res) => res.data);
}

export function deactivateSchool(id: string) {
  return apiClient.patch<void>(`/schools/${id}/deactivate`);
}

export function deleteSchool(id: string) {
  return apiClient.delete<void>(`/schools/${id}`);
}

export function listDepartments() {
  return apiClient.get<DepartmentResponse[]>('/departments').then((res) => res.data);
}

export function searchDepartments(search: string | undefined, schoolId: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<DepartmentResponse>>('/departments/search', { params: { search, schoolId, page, size } })
    .then((res) => res.data);
}

export function getDepartment(id: string) {
  return apiClient.get<DepartmentResponse>(`/departments/${id}`).then((res) => res.data);
}

export function createDepartment(request: DepartmentRequest) {
  return apiClient.post<DepartmentResponse>('/departments', request).then((res) => res.data);
}

export function updateDepartment(id: string, request: DepartmentRequest) {
  return apiClient.put<DepartmentResponse>(`/departments/${id}`, request).then((res) => res.data);
}

export function deactivateDepartment(id: string) {
  return apiClient.patch<void>(`/departments/${id}/deactivate`);
}

export const organizationService = {
  listSchools, searchSchools, getSchool, createSchool, updateSchool, deactivateSchool, deleteSchool,
  listDepartments, searchDepartments, getDepartment, createDepartment, updateDepartment, deactivateDepartment,
};
export default organizationService;
