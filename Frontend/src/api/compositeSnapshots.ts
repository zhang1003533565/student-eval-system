import { apiGet, apiPost, apiPut } from '@/api/httpClient';
import type { EducationLevel, PageResponse } from '@/types/common';

export interface CompositeWeightItem {
  id: number;
  educationLevel: EducationLevel;
  moralBaseWeight: number;
  moralExtraWeight: number;
  intellectualBaseWeight: number;
  intellectualExtraWeight: number;
  physicalBaseWeight: number;
  physicalExtraWeight: number;
  updatedAt: string;
}

export interface UpsertCompositeWeightPayload {
  educationLevel: EducationLevel;
  moralBaseWeight: number;
  moralExtraWeight: number;
  intellectualBaseWeight: number;
  intellectualExtraWeight: number;
  physicalBaseWeight: number;
  physicalExtraWeight: number;
}

export interface RefreshCompositeSnapshotPayload {
  academicYear: string;
  educationLevel: EducationLevel;
  classId?: number;
}

export interface RefreshCompositeSnapshotResult {
  refreshLogId: number;
  academicYear: string;
  educationLevel: EducationLevel;
  refreshCount: number;
  refreshedAt: string;
}

export interface CompositeSnapshotItem {
  id: number;
  academicYear: string;
  scopeType: string;
  className: string | null;
  studentId: number;
  studentNo: string;
  studentName: string;
  grade: string | null;
  rankNo: number | null;
  moralBaseScore: number;
  moralExtraScore: number;
  intellectualBaseScore: number;
  intellectualExtraScore: number;
  physicalBaseScore: number;
  physicalExtraScore: number;
  totalScore: number;
  dimensionScoresJson: string | null;
  updatedAt: string;
}

export interface CompositeRefreshLogItem {
  id: number;
  academicYear: string;
  scopeType: string;
  scopeOwnerId: number | null;
  updatedByUserId: number;
  updatedByName: string | null;
  updatedByRole: string | null;
  refreshCount: number;
  createdAt: string;
}

export function listCompositeWeightsApi(signal?: AbortSignal) {
  return apiGet<CompositeWeightItem[]>('/composite/weights', undefined, signal);
}

export function upsertCompositeWeightApi(payload: UpsertCompositeWeightPayload) {
  return apiPut<CompositeWeightItem, UpsertCompositeWeightPayload>('/composite/weights', payload);
}

export function listCompositeSnapshotsApi(
  params: {
    academicYear?: string;
    educationLevel?: EducationLevel;
    className?: string;
    page: number;
    size: number;
  },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<CompositeSnapshotItem>>('/composite/snapshots', params, signal);
}

export function refreshCompositeSnapshotsApi(payload: RefreshCompositeSnapshotPayload) {
  return apiPost<RefreshCompositeSnapshotResult, RefreshCompositeSnapshotPayload>(
    '/composite/snapshots/refresh',
    payload,
  );
}

export function listCompositeRefreshLogsApi(params: { page: number; size: number }, signal?: AbortSignal) {
  return apiGet<PageResponse<CompositeRefreshLogItem>>('/composite/refresh-logs', params, signal);
}
