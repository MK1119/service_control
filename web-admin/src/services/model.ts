import { api } from './api';

// Types
export interface ModelProvider {
  id: string;
  name: string;
  provider: 'openai' | 'anthropic' | 'alibaba' | 'deepseek' | 'local';
  modelType: 'chat' | 'embedding' | 'completion' | 'image';
  endpoint: string;
  apiKey?: string;
  maxTokens?: number;
  status: 'active' | 'inactive';
  tenantId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ModelCreateRequest {
  name: string;
  provider: string;
  modelType?: string;
  endpoint: string;
  apiKey?: string;
  maxTokens?: number;
  status?: string;
}

export interface ModelUpdateRequest {
  name?: string;
  provider?: string;
  modelType?: string;
  endpoint?: string;
  apiKey?: string;
  maxTokens?: number;
  status?: string;
}

export interface ModelListParams {
  page: number;
  pageSize: number;
  name?: string;
  provider?: string;
  status?: string;
}

export interface ModelListResponse {
  items: ModelProvider[];
  total: number;
}

// API functions
export const getModelList = (params: ModelListParams): Promise<ModelListResponse> =>
  api.get<ModelListResponse>('/admin/models', { params });

export const getModelById = (id: string): Promise<ModelProvider> =>
  api.get<ModelProvider>(`/admin/models/${id}`);

export const createModel = (data: ModelCreateRequest): Promise<ModelProvider> =>
  api.post<ModelProvider>('/admin/models', data);

export const updateModel = (id: string, data: ModelUpdateRequest): Promise<ModelProvider> =>
  api.put<ModelProvider>(`/admin/models/${id}`, data);

export const deleteModel = (id: string): Promise<void> =>
  api.delete(`/admin/models/${id}`);

export const checkModelHealth = (id: string): Promise<boolean> =>
  api.get<boolean>(`/admin/models/${id}/health`);

export const getModelUsage = (id: string, params?: { startDate: string; endDate: string }): Promise<{
  totalRequests: number;
  totalTokens: number;
  avgLatency: number;
  errorRate: number;
}> =>
  api.get(`/admin/models/${id}/usage`, { params });
