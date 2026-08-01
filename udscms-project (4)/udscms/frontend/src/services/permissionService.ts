import { apiClient } from '@/services/apiClient';
import { PageResponse, PermissionRequest, PermissionResponse } from '@/types/administration';

const BASE_PATH = '/permissions';

export function listPermissions() {
  return apiClient.get<PermissionResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchPermissions(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<PermissionResponse>>(`${BASE_PATH}/search`, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getPermission(id: string) {
  return apiClient.get<PermissionResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createPermission(request: PermissionRequest) {
  return apiClient.post<PermissionResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updatePermission(id: string, request: PermissionRequest) {
  return apiClient.put<PermissionResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deletePermission(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const permissionService = {
  listPermissions, searchPermissions, getPermission, createPermission, updatePermission, deletePermission,
};
export default permissionService;
