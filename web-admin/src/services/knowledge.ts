import { api } from './api';

// Knowledge Base Types
export interface KnowledgeBase {
  id: string;
  name: string;
  description?: string;
  tenantId: string;
  tenantName?: string;
  embeddingModel: string;
  embeddingDimension?: number;
  chunkSize: number;
  chunkOverlap: number;
  documentCount: number;
  status: 'active' | 'inactive';
  createdAt: string;
  updatedAt: string;
}

export interface Document {
  id: string;
  filename: string;
  fileType: string;
  fileSize: number;
  chunkCount: number;
  status: 'processing' | 'completed' | 'failed';
  knowledgeBaseId: string;
  createdAt: string;
}

export interface KnowledgeListParams {
  page: number;
  pageSize: number;
  name?: string;
  status?: string;
}

export interface KnowledgeListResponse {
  items: KnowledgeBase[];
  total: number;
}

// Channel Types
export interface Channel {
  id: string;
  name: string;
  type: 'feishu' | 'dingtalk' | 'wechat' | 'webhook' | 'api';
  status: 'active' | 'inactive';
  tenantId: string;
  tenantName?: string;
  agentId?: string;
  agentName?: string;
  feishuAppId?: string;
  feishuAppSecret?: string;
  feishuEncryptKey?: string;
  feishuVerificationToken?: string;
  webhookUrl?: string;
  lastActiveAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChannelCreateRequest {
  name: string;
  type: string;
  status?: string;
  agentId?: string;
  feishuAppId?: string;
  feishuAppSecret?: string;
  feishuEncryptKey?: string;
  feishuVerificationToken?: string;
}

export interface ChannelUpdateRequest {
  name?: string;
  type?: string;
  status?: string;
  agentId?: string;
  feishuAppId?: string;
  feishuAppSecret?: string;
  feishuEncryptKey?: string;
  feishuVerificationToken?: string;
}

export interface ChannelListParams {
  page: number;
  pageSize: number;
  name?: string;
  type?: string;
  status?: string;
}

export interface ChannelListResponse {
  items: Channel[];
  total: number;
}

// Knowledge Base API functions
export const getKnowledgeList = (params: KnowledgeListParams): Promise<KnowledgeListResponse> =>
  api.get<KnowledgeListResponse>('/admin/knowledge', { params });

export const getKnowledgeById = (id: string): Promise<KnowledgeBase> =>
  api.get<KnowledgeBase>(`/admin/knowledge/${id}`);

export const createKnowledgeBase = (data: Partial<KnowledgeBase>): Promise<KnowledgeBase> =>
  api.post<KnowledgeBase>('/admin/knowledge', data);

export const updateKnowledgeBase = (id: string, data: Partial<KnowledgeBase>): Promise<KnowledgeBase> =>
  api.put<KnowledgeBase>(`/admin/knowledge/${id}`, data);

export const deleteKnowledgeBase = (id: string): Promise<void> =>
  api.delete(`/admin/knowledge/${id}`);

export const getDocuments = (knowledgeBaseId: string): Promise<Document[]> =>
  api.get<Document[]>(`/admin/knowledge/${knowledgeBaseId}/documents`);

export const uploadDocument = (knowledgeBaseId: string, file: File): Promise<Document> => {
  const formData = new FormData();
  formData.append('file', file);
  return api.post<Document>(`/admin/knowledge/${knowledgeBaseId}/documents`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
};

export const deleteDocument = (documentId: string): Promise<void> =>
  api.delete(`/admin/documents/${documentId}`);

// Channel API functions
export const getChannelList = (params: ChannelListParams): Promise<ChannelListResponse> =>
  api.get<ChannelListResponse>('/admin/channels', { params });

export const getChannelById = (id: string): Promise<Channel> =>
  api.get<Channel>(`/admin/channels/${id}`);

export const createChannel = (data: ChannelCreateRequest): Promise<Channel> =>
  api.post<Channel>('/admin/channels', data);

export const updateChannel = (id: string, data: ChannelUpdateRequest): Promise<Channel> =>
  api.put<Channel>(`/admin/channels/${id}`, data);

export const deleteChannel = (id: string): Promise<void> =>
  api.delete(`/admin/channels/${id}`);

export const getChannelStats = (id: string): Promise<{
  totalMessages: number;
  todayMessages: number;
  avgResponseTime: number;
}> =>
  api.get(`/admin/channels/${id}/stats`);
