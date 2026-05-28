import { api } from './api';

// Types
export interface Tenant {
  id: string;
  name: string;
  contactPerson: string;
  contactEmail: string;
  contactPhone?: string;
  plan: 'free' | 'basic' | 'pro' | 'enterprise';
  status: 'active' | 'inactive' | 'suspended';
  maxUsers: number;
  description?: string;
  createdAt: string;
  updatedAt: string;
}

export interface TenantCreateRequest {
  name: string;
  contactPerson: string;
  contactEmail: string;
  contactPhone?: string;
  plan: string;
  status?: string;
  maxUsers?: number;
  description?: string;
}

export interface TenantUpdateRequest {
  name?: string;
  contactPerson?: string;
  contactEmail?: string;
  contactPhone?: string;
  plan?: string;
  status?: string;
  maxUsers?: number;
  description?: string;
}

export interface TenantListParams {
  page: number;
  pageSize: number;
  name?: string;
  status?: string;
}

export interface TenantListResponse {
  items: Tenant[];
  total: number;
}

// API functions
export const getTenantList = (params: TenantListParams): Promise<TenantListResponse> =>
  api.get<TenantListResponse>('/admin/tenants', { params });

export const getTenantById = (id: string): Promise<Tenant> =>
  api.get<Tenant>(`/admin/tenants/${id}`);

export const createTenant = (data: TenantCreateRequest): Promise<Tenant> =>
  api.post<Tenant>('/admin/tenants', data);

export const updateTenant = (id: string, data: TenantUpdateRequest): Promise<Tenant> =>
  api.put<Tenant>(`/admin/tenants/${id}`, data);

export const deleteTenant = (id: string): Promise<void> =>
  api.delete(`/admin/tenants/${id}`);

export const suspendTenant = (id: string): Promise<Tenant> =>
  api.post<Tenant>(`/admin/tenants/${id}/suspend`);

export const activateTenant = (id: string): Promise<Tenant> =>
  api.post<Tenant>(`/admin/tenants/${id}/activate`);
