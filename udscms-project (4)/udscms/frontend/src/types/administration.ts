export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserResponse {
  id: string;
  username: string;
  fullName: string;
  email: string;
  departmentName: string | null;
  roles: string[];
  active: boolean;
  lastLogin: string | null;
}

export interface CreateUserRequest {
  username: string;
  fullName: string;
  email: string;
  departmentId?: string | null;
  roles: string[];
}

export interface UpdateUserRequest {
  fullName: string;
  email: string;
  departmentId?: string | null;
  roles: string[];
  active: boolean;
}

export interface RoleResponse {
  id: string;
  roleName: string;
  description: string | null;
  permissions: string[];
  assignedUserCount: number;
}

export interface RoleRequest {
  roleName: string;
  description?: string | null;
  permissionNames: string[];
}

export interface PermissionResponse {
  id: string;
  permissionName: string;
  description: string | null;
  assignedRoleCount: number;
}

export interface PermissionRequest {
  permissionName: string;
  description?: string | null;
}

export interface SchoolResponse {
  id: string;
  schoolCode: string;
  schoolName: string;
  status: string;
}

export interface SchoolRequest {
  schoolCode: string;
  schoolName: string;
}

export interface DepartmentResponse {
  id: string;
  departmentCode: string;
  departmentName: string;
  status: string;
  schoolId: string;
  schoolName: string;
}

export interface DepartmentRequest {
  departmentCode: string;
  departmentName: string;
  schoolId: string;
}

export interface ProgrammeResponse {
  id: string;
  programmeCode: string;
  programmeName: string;
  level: string | null;
  duration: number | null;
  status: string;
  departmentId: string;
  departmentName: string;
}

export interface ProgrammeRequest {
  programmeCode: string;
  programmeName: string;
  level?: string | null;
  duration?: number | null;
  departmentId: string;
}
