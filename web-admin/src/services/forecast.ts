import { api } from './api';

// Types
export interface ForecastTask {
  id: string;
  name: string;
  description?: string;
  tenantId: string;
  tenantName?: string;
  modelName: string;
  taskType: 'llm_forecast' | 'time_series' | 'classification' | 'regression';
  status: 'running' | 'completed' | 'failed' | 'pending' | 'paused';
  progress?: number;
  cronExpression?: string;
  dataConfig?: string;
  promptTemplate?: string;
  lastRunAt?: string;
  lastResult?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ForecastCreateRequest {
  name: string;
  description?: string;
  modelName: string;
  taskType: string;
  cronExpression?: string;
  dataConfig?: string;
  promptTemplate?: string;
  status?: string;
}

export interface ForecastUpdateRequest {
  name?: string;
  description?: string;
  modelName?: string;
  taskType?: string;
  cronExpression?: string;
  dataConfig?: string;
  promptTemplate?: string;
  status?: string;
}

export interface ForecastListParams {
  page: number;
  pageSize: number;
  name?: string;
  status?: string;
  taskType?: string;
}

export interface ForecastListResponse {
  items: ForecastTask[];
  total: number;
}

export interface ForecastResult {
  taskId: string;
  status: 'success' | 'failed';
  output: string;
  metrics?: {
    accuracy?: number;
    confidence?: number;
    executionTime: number;
  };
  executedAt: string;
}

// API functions
export const getForecastList = (params: ForecastListParams): Promise<ForecastListResponse> =>
  api.get<ForecastListResponse>('/admin/forecasts', { params });

export const getForecastById = (id: string): Promise<ForecastTask> =>
  api.get<ForecastTask>(`/admin/forecasts/${id}`);

export const createForecast = (data: ForecastCreateRequest): Promise<ForecastTask> =>
  api.post<ForecastTask>('/admin/forecasts', data);

export const updateForecast = (id: string, data: ForecastUpdateRequest): Promise<ForecastTask> =>
  api.put<ForecastTask>(`/admin/forecasts/${id}`, data);

export const deleteForecast = (id: string): Promise<void> =>
  api.delete(`/admin/forecasts/${id}`);

export const triggerForecast = (id: string): Promise<{ jobId: string }> =>
  api.post(`/admin/forecasts/${id}/trigger`);

export const pauseForecast = (id: string): Promise<ForecastTask> =>
  api.post<ForecastTask>(`/admin/forecasts/${id}/pause`);

export const resumeForecast = (id: string): Promise<ForecastTask> =>
  api.post<ForecastTask>(`/admin/forecasts/${id}/resume`);

export const getForecastResults = (id: string, params?: { page: number; pageSize: number }): Promise<{
  items: ForecastResult[];
  total: number;
}> =>
  api.get(`/admin/forecasts/${id}/results`, { params });

export const getForecastHistory = (id: string): Promise<Array<{
  id: string;
  status: string;
  executedAt: string;
  duration: number;
}>> =>
  api.get(`/admin/forecasts/${id}/history`);
