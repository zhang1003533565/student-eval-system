import axios, { AxiosError } from 'axios';
import type { AxiosRequestConfig } from 'axios';
import type { ApiResponse } from '@/types/common';

const DEFAULT_TIMEOUT_MS = 15000;
const TOKEN_STORAGE_KEY = 'student_eval_token';

let unauthorizedHandler: (() => void) | null = null;

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

export function registerUnauthorizedHandler(handler: () => void): void {
  unauthorizedHandler = handler;
}

export const httpClient = axios.create({
  baseURL: '/api',
  timeout: DEFAULT_TIMEOUT_MS,
});

httpClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers = config.headers ?? {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

httpClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status;
    const reqUrl = error.config?.url ?? '';
    if (status === 401 && !reqUrl.includes('/auth/login')) {
      setStoredToken(null);
      unauthorizedHandler?.();
    }
    const serverMsg = error.response?.data?.message;
    if (serverMsg) {
      return Promise.reject(new Error(serverMsg));
    }
    return Promise.reject(error);
  },
);

export async function apiGet<T>(
  url: string,
  params?: Record<string, unknown>,
  signal?: AbortSignal,
): Promise<ApiResponse<T>> {
  const config: AxiosRequestConfig = { params, signal };
  const response = await httpClient.get<ApiResponse<T>>(url, config);
  return response.data;
}

export async function apiPost<T, B = unknown>(
  url: string,
  body?: B,
  signal?: AbortSignal,
): Promise<ApiResponse<T>> {
  const config: AxiosRequestConfig = { signal };
  const response = await httpClient.post<ApiResponse<T>>(url, body, config);
  return response.data;
}

export async function apiPut<T, B = unknown>(
  url: string,
  body?: B,
  signal?: AbortSignal,
): Promise<ApiResponse<T>> {
  const config: AxiosRequestConfig = { signal };
  const response = await httpClient.put<ApiResponse<T>>(url, body, config);
  return response.data;
}

export async function apiDelete<T = null>(
  url: string,
  signal?: AbortSignal,
): Promise<ApiResponse<T>> {
  const config: AxiosRequestConfig = { signal };
  const response = await httpClient.delete<ApiResponse<T>>(url, config);
  return response.data;
}
