import { apiGet, apiPost } from '@/api/httpClient';
import type { RoleCode } from '@/types/common';

export interface CurrentUser {
  id: number;
  username: string;
  nickname: string | null;
  role: RoleCode;
  avatarUrl: string | null;
  passwordResetRequired: boolean;
  studentId: number | null;
}

export interface LoginPayload {
  username: string;
  password: string;
}

export interface LoginResult {
  token: string;
  user: CurrentUser;
}

export interface ChangePasswordPayload {
  oldPassword: string;
  newPassword: string;
}

export interface SysUserOption {
  id: number;
  username: string;
  nickname: string | null;
  role: RoleCode;
}

export function loginApi(payload: LoginPayload) {
  return apiPost<LoginResult, LoginPayload>('/auth/login', payload);
}

export function fetchCurrentUserApi(signal?: AbortSignal) {
  return apiGet<CurrentUser>('/auth/me', undefined, signal);
}

export function changePasswordApi(payload: ChangePasswordPayload) {
  return apiPost<null, ChangePasswordPayload>('/auth/change-password', payload);
}

export function listUserOptionsApi(role: RoleCode = 'TEACHER', signal?: AbortSignal) {
  return apiGet<SysUserOption[]>('/sys/users/options', { role }, signal);
}
