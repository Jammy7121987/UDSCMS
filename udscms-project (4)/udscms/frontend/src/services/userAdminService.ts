import { apiClient } from '@/services/apiClient';
import { CreateUserRequest, PageResponse, UpdateUserRequest, UserResponse } from '@/types/administration';

const BASE_PATH = '/users';

export function searchUsers(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<UserResponse>>(BASE_PATH, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getUser(id: string) {
  return apiClient.get<UserResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createUser(request: CreateUserRequest) {
  return apiClient.post<UserResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateUser(id: string, request: UpdateUserRequest) {
  return apiClient.put<UserResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deactivateUser(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/deactivate`);
}

export function resetPassword(id: string) {
  return apiClient
    .post<{ temporaryPassword: string }>(`${BASE_PATH}/${id}/reset-password`)
    .then((res) => res.data);
}

export const userAdminService = {
  searchUsers,
  getUser,
  createUser,
  updateUser,
  deactivateUser,
  resetPassword,
};

export default userAdminService;
