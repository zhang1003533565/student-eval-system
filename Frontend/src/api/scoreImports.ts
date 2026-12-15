import { apiDelete, apiGet, apiPost, apiPut, httpClient } from '@/api/httpClient';
import type { ApiResponse, PageResponse } from '@/types/common';

export interface ScoreAcademicYearItem {
  id: number;
  name: string;
  status: string;
  isCurrent: boolean;
  createdAt: string;
}

export interface ScoreAcademicYearPayload {
  name: string;
  status?: string;
  isCurrent?: boolean;
}

export interface ScoreSubjectItem {
  id: number;
  subjectName: string;
  category: string;
  createdAt: string;
}

export interface ScoreSubjectPayload {
  subjectName: string;
  category?: string;
}

export interface ScoreSubjectRecordItem {
  id: number;
  studentId: number;
  studentNo: string;
  studentName: string;
  classId: number | null;
  className: string;
  subjectId: number;
  subjectName: string;
  semester: string;
  score: number;
  updatedAt: string;
}

export interface UpsertScoreSubjectRecordPayload {
  studentId: number;
  subjectId: number;
  semester: string;
  score: number;
}

export interface ScoreImportBatchItem {
  id: string;
  semester: string;
  className: string | null;
  createdScoreCount: number;
  updatedScoreCount: number;
  unchangedScoreCount: number;
  errorCount: number;
  undone: boolean;
  createdByUserId: number;
  createdByName: string | null;
  createdByRole: string | null;
  createdAt: string;
}

export interface ScoreImportDetailRow {
  id: number;
  scoreId: number | null;
  actionType: string;
  previousScore: number | null;
  currentScore: number | null;
  studentId: number;
  studentNo: string;
  studentName: string;
  subjectId: number;
  subjectName: string;
  semester: string;
}

export interface ScoreImportBatchDetail {
  batch: ScoreImportBatchItem;
  items: ScoreImportDetailRow[];
  errors: string[];
}

export interface ScoreImportUndoResult {
  batchId: string;
  undone: boolean;
  rolledBackCount: number;
  deletedCount: number;
  notice: string;
}

export function listAcademicYearsApi(params: { page: number; size: number }, signal?: AbortSignal) {
  return apiGet<PageResponse<ScoreAcademicYearItem>>('/score/academic-years', params, signal);
}

export function createAcademicYearApi(payload: ScoreAcademicYearPayload) {
  return apiPost<ScoreAcademicYearItem, ScoreAcademicYearPayload>('/score/academic-years', payload);
}

export function setCurrentAcademicYearApi(id: number) {
  return apiPost<ScoreAcademicYearItem>(`/score/academic-years/${id}/set-current`);
}

export function deleteAcademicYearApi(id: number) {
  return apiDelete(`/score/academic-years/${id}`);
}

export function listSubjectsApi(
  params: { keyword?: string; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<ScoreSubjectItem>>('/score/subjects', params, signal);
}

export function createSubjectApi(payload: ScoreSubjectPayload) {
  return apiPost<ScoreSubjectItem, ScoreSubjectPayload>('/score/subjects', payload);
}

export function updateSubjectApi(id: number, payload: ScoreSubjectPayload) {
  return apiPut<ScoreSubjectItem, ScoreSubjectPayload>(`/score/subjects/${id}`, payload);
}

export function deleteSubjectApi(id: number) {
  return apiDelete(`/score/subjects/${id}`);
}

export function listSubjectRecordsApi(
  params: {
    studentId?: number;
    subjectId?: number;
    semester?: string;
    page: number;
    size: number;
  },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<ScoreSubjectRecordItem>>('/score/subject-records', params, signal);
}

export function upsertSubjectRecordApi(payload: UpsertScoreSubjectRecordPayload) {
  return apiPost<ScoreSubjectRecordItem, UpsertScoreSubjectRecordPayload>('/score/subject-records', payload);
}

export function deleteSubjectRecordApi(id: number) {
  return apiDelete(`/score/subject-records/${id}`);
}

export function listImportBatchesApi(params: { page: number; size: number }, signal?: AbortSignal) {
  return apiGet<PageResponse<ScoreImportBatchItem>>('/score/imports', params, signal);
}

export function getImportBatchDetailApi(batchId: string, signal?: AbortSignal) {
  return apiGet<ScoreImportBatchDetail>(`/score/imports/${batchId}`, undefined, signal);
}

export async function uploadScoreCsvApi(
  semester: string,
  className: string | undefined,
  file: File,
): Promise<ApiResponse<ScoreImportBatchDetail>> {
  const formData = new FormData();
  formData.append('semester', semester);
  if (className) {
    formData.append('className', className);
  }
  formData.append('file', file);
  const res = await httpClient.post<ApiResponse<ScoreImportBatchDetail>>('/score/imports/csv', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data;
}

export function undoImportBatchApi(batchId: string) {
  return apiPost<ScoreImportUndoResult>(`/score/imports/${batchId}/undo`);
}
