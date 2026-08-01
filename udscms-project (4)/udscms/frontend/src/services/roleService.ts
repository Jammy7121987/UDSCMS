import { apiClient } from '@/services/apiClient';
import { PageResponse, RoleRequest, RoleResponse } from '@/types/administration';

const BASE_PATH = '/roles';

export function listRoles() {
  return apiClient.get<RoleResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchRoles(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<RoleResponse>>(`${BASE_PATH}/search`, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getRole(id: string) {
  return apiClient.get<RoleResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createRole(request: RoleRequest) {
  return apiClient.post<RoleResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateRole(id: string, request: RoleRequest) {
  return apiClient.put<RoleResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deleteRole(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const roleService = { listRoles, searchRoles, getRole, createRole, updateRole, deleteRole };
export default roleService;
