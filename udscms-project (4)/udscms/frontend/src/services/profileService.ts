import { apiClient } from '@/services/apiClient';

/**
 * User Profile service (SCR-022). Backed by:
 *  - GET  /users/me            (self-service profile view, any authenticated user)
 *  - POST /auth/change-password
 * Isolated from other module services per UDSCMS-012 Section 13.
 */

export interface UserProfile {
  id: string;
  username: string;
  fullName: string;
  email: string;
  departmentName: string | null;
  roles: string[];
  active: boolean;
  lastLogin: string | null;
}

export interface ChangePasswordPayload {
  currentPassword: string;
  newPassword: string;
}

export function getMyProfile() {
  return apiClient.get<UserProfile>('/users/me').then((res) => res.data);
}

export function changePassword(payload: ChangePasswordPayload) {
  return apiClient.post<void>('/auth/change-password', payload);
}

export const profileService = { getMyProfile, changePassword };
export default profileService;
