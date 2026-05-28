import { api } from './api';

// Types
export interface Agent {
  id: string;
  name: string;
  description?: string;
  modelName: string;
  type: 'chat' | 'completion' | 'function';
  status: 'active' | 'inactive';
  tenantId: string;
  tenantName?: string;
  systemPrompt?: string;
  temperature?: number;
  maxTokens?: number;
  createdAt: string;
  updatedAt: string;
}

export interface AgentCreateRequest {
  name: string;
  description?: string;
  modelName: string;
  type?: string;
  status?: string;
  systemPrompt?: string;
  temperature?: number;
  maxTokens?: number;
}

export interface AgentUpdateRequest {
  name?: string;
  description?: string;
  modelName?: string;
  type?: string;
  status?: string;
  systemPrompt?: string;
  temperature?: number;
  maxTokens?: number;
}

export interface AgentListParams {
  page: number;
  pageSize: number;
  name?: string;
  type?: string;
  status?: string;
}

export interface AgentListResponse {
  items: Agent[];
  total: number;
}

export interface ChatRequest {
  message: string;
  history: Array<{ role: string; content: string }>;
}

export interface ChatResponse {
  reply: string;
  usage?: {
    promptTokens: number;
    completionTokens: number;
    totalTokens: number;
  };
}

// API functions
export const getAgentList = (params: AgentListParams): Promise<AgentListResponse> =>
  api.get<AgentListResponse>('/admin/agents', { params });

export const getAgentById = (id: string): Promise<Agent> =>
  api.get<Agent>(`/admin/agents/${id}`);

export const createAgent = (data: AgentCreateRequest): Promise<Agent> =>
  api.post<Agent>('/admin/agents', data);

export const updateAgent = (id: string, data: AgentUpdateRequest): Promise<Agent> =>
  api.put<Agent>(`/admin/agents/${id}`, data);

export const deleteAgent = (id: string): Promise<void> =>
  api.delete(`/admin/agents/${id}`);

export const testChat = (agentId: string, data: ChatRequest): Promise<ChatResponse> =>
  api.post<ChatResponse>(`/admin/agents/${agentId}/chat`, data);

export const getAgentLogs = (agentId: string, params?: { page: number; pageSize: number }): Promise<{
  items: Array<{
    id: string;
    role: string;
    content: string;
    tokens: number;
    createdAt: string;
  }>;
  total: number;
}> =>
  api.get(`/admin/agents/${agentId}/logs`, { params });
