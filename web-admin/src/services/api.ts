import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const request: AxiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor - attach JWT token
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  },
);

// Response interceptor - handle errors and token refresh
request.interceptors.response.use(
  (response: AxiosResponse) => {
    return response;
  },
  (error) => {
    if (error.response) {
      const { status } = error.response;

      if (status === 401) {
        // Token expired or invalid
        localStorage.removeItem('token');
        window.location.href = '/login';
      } else if (status === 403) {
        console.error('没有权限执行此操作');
      } else if (status === 500) {
        console.error('服务器内部错误');
      }
    } else if (error.message?.includes('timeout')) {
      console.error('请求超时');
    } else {
      console.error('网络错误');
    }

    return Promise.reject(error);
  },
);

// Generic API helper functions
export const api = {
  get: <T>(url: string, config?: AxiosRequestConfig): Promise<T> =>
    request.get(url, config).then((res) => res.data),

  post: <T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> =>
    request.post(url, data, config).then((res) => res.data),

  put: <T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> =>
    request.put(url, data, config).then((res) => res.data),

  patch: <T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> =>
    request.patch(url, data, config).then((res) => res.data),

  delete: <T>(url: string, config?: AxiosRequestConfig): Promise<T> =>
    request.delete(url, config).then((res) => res.data),
};

// Dashboard API
export interface DashboardStats {
  totalTenants: number;
  activeTenants: number;
  totalUsers: number;
  activeUsers: number;
  totalAgents: number;
  totalModels: number;
  totalKnowledge: number;
  apiCallsToday: number;
  apiCallsTrend: number;
  recentActivities: Array<{
    id: string;
    type: string;
    message: string;
    time: string;
  }>;
}

export const getDashboardStats = (): Promise<DashboardStats> =>
  api.get<DashboardStats>('/admin/dashboard/stats');

export const login = (username: string, password: string): Promise<{ token: string; user: { id: string; username: string; role: string } }> =>
  api.post('/admin/auth/login', { username, password });

export const logout = (): Promise<void> =>
  api.post('/admin/auth/logout');

export default request;
