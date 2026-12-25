import { apiGet, apiPost } from '@/api/httpClient';
import type { PageResponse, RoleCode } from '@/types/common';

export interface SysUserListItem {
  id: number;
  username: string;
  nickname: string | null;
  role: RoleCode;
  passwordResetRequired: boolean;
  createdAt: string;
}

export interface ListSysUsersParams {
  role?: RoleCode;
  page: number;
  size: number;
}

export interface CreateSysUserPayload {
  username: string;
  password: string;
  nickname: string;
  role: RoleCode;
}

export function listSysUsersApi(params: ListSysUsersParams, signal?: AbortSignal) {
  return apiGet<PageResponse<SysUserListItem>>(
    '/sys/users',
    { role: params.role, page: params.page, size: params.size },
    signal,
  );
}

export function createSysUserApi(payload: CreateSysUserPayload) {
  return apiPost<SysUserListItem, CreateSysUserPayload>('/sys/users', payload);
}
