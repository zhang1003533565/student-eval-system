import { apiGet } from '@/api/httpClient';
import type { ApiResponse } from '@/types/common';

export interface HealthStatus {
  status: string;
  service: string;
  timestamp: string;
}

export function fetchHealth(signal?: AbortSignal): Promise<ApiResponse<HealthStatus>> {
  return apiGet<HealthStatus>('/health', undefined, signal);
}
