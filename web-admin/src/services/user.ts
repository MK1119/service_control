import { api } from './api';

// Types
export interface User {
  id: string;
  username: string;
  email: string;
  realName?: string;
  phone?: string;
  role: 'super_admin' | 'admin' | 'user';
  status: 'active' | 'inactive';
  tenantId: string;
  tenantName?: string;
  lastLoginAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface UserCreateRequest {
  username: string;
  email: string;
  password: string;
  realName?: string;
  phone?: string;
  role?: string;
  tenantId?: string;
}

export interface UserUpdateRequest {
  email?: string;
  realName?: string;
  phone?: string;
  role?: string;
  status?: string;
}

export interface UserListParams {
  page: number;
  pageSize: number;
  username?: string;
  email?: string;
  role?: string;
  status?: string;
}

export interface UserListResponse {
  items: User[];
  total: number;
}

// API functions
export const getUserList = (params: UserListParams): Promise<UserListResponse> =>
  api.get<UserListResponse>('/admin/users', { params });

export const getUserById = (id: string): Promise<User> =>
  api.get<User>(`/admin/users/${id}`);

export const createUser = (data: UserCreateRequest): Promise<User> =>
  api.post<User>('/admin/users', data);

export const updateUser = (id: string, data: UserUpdateRequest): Promise<User> =>
  api.put<User>(`/admin/users/${id}`, data);

export const deleteUser = (id: string): Promise<void> =>
  api.delete(`/admin/users/${id}`);

export const resetPassword = (id: string): Promise<{ temporaryPassword: string }> =>
  api.post(`/admin/users/${id}/reset-password`);

export const changePassword = (id: string, oldPassword: string, newPassword: string): Promise<void> =>
  api.post(`/admin/users/${id}/change-password`, { oldPassword, newPassword });
