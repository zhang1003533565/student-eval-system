import { apiDelete, apiGet, apiPost, apiPut } from '@/api/httpClient';
import type { EducationLevel, PageResponse } from '@/types/common';

export interface ExtraTemplateItemSummary {
  id: number;
  educationLevel: EducationLevel;
  name: string;
  scoreType: string;
  maxScore: number | null;
  description: string | null;
  proofRequirement: string | null;
  status: string;
  createdAt: string;
}

export interface ExtraTemplatePayload {
  educationLevel: EducationLevel;
  name: string;
  scoreType: string;
  maxScore?: number | null;
  description?: string;
  proofRequirement?: string;
}

export interface ExtraLevelRuleNode {
  id: number;
  levelName: string;
  score: number;
}

export interface ExtraAuthorRuleNode {
  id: number;
  levelRuleId: number | null;
  authorLabel: string;
  mode: string;
  ratio: number | null;
  fixedScore: number | null;
}

export interface ExtraTemplateItemNode {
  id: number;
  itemName: string;
  description: string | null;
  maxAuthors: number | null;
  sameEventMaxCount: number | null;
  scoreDirection: string;
  levelRules: ExtraLevelRuleNode[];
  authorRules: ExtraAuthorRuleNode[];
}

export interface ExtraTemplateDetail {
  template: ExtraTemplateItemSummary;
  items: ExtraTemplateItemNode[];
}

export interface CreateExtraTemplateItemPayload {
  itemName: string;
  description?: string;
  maxAuthors?: number | null;
  sameEventMaxCount?: number | null;
  scoreDirection?: string;
  levelRules: { levelName: string; score: number }[];
  authorRules?: { authorLabel: string; mode: string; ratio?: number; fixedScore?: number }[];
}

export interface ExtraPeriodItem {
  id: number;
  batchCode: string;
  academicYear: string;
  educationLevel: EducationLevel;
  teacherId: number;
  periodType: string;
  periodNo: number;
  displayName: string;
  startTime: string;
  endTime: string;
  status: string;
  createdAt: string;
}

export interface CreateExtraPeriodPayload {
  academicYear: string;
  educationLevel: EducationLevel;
  displayName: string;
  startTime: string;
  endTime: string;
}

export interface ExtraWindowItem {
  id: number;
  periodId: number;
  className: string;
  teacherId: number;
  enabled: boolean;
  startTime: string;
  endTime: string;
}

export interface CreateExtraWindowPayload {
  periodId: number;
  className: string;
  enabled?: boolean;
  startTime: string;
  endTime: string;
}

export interface ExtraApplicationListItem {
  id: number;
  studentId: number;
  studentNo: string;
  studentName: string;
  className: string;
  academicYear: string;
  scoreType: string;
  templateId: number;
  templateName: string;
  itemId: number;
  itemName: string;
  certName: string;
  achievementCode: string | null;
  expectedScore: number;
  status: string;
  reviewStage: string;
  committeeStatus: string;
  teacherStatus: string;
  withdrawalStatus: string;
  returnReason: string | null;
  currentRevisionNo: number;
  updatedAt: string;
}

export interface ExtraApplicationEventNode {
  id: number;
  revisionNo: number;
  eventType: string;
  fromStatus: string | null;
  toStatus: string;
  reviewStage: string | null;
  operatorId: number;
  operatorName: string | null;
  operatorRole: string | null;
  comment: string | null;
  occurredAt: string;
}

export interface ExtraApplicationDetail {
  application: ExtraApplicationListItem;
  detailDesc: string | null;
  awardTime: string | null;
  proofText: string | null;
  proofFilesJson: string | null;
  events: ExtraApplicationEventNode[];
}

export interface SubmitExtraApplicationPayload {
  submissionWindowId: number;
  templateId: number;
  itemId: number;
  levelRuleId: number;
  authorRuleId?: number | null;
  certName: string;
  achievementCode?: string;
  detailDesc?: string;
  proofText?: string;
}

export interface ReviewExtraApplicationPayload {
  action: 'APPROVE' | 'RETURN' | 'REJECT';
  comment?: string;
}

export function listExtraTemplatesApi(
  params: { educationLevel?: EducationLevel; scoreType?: string; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<ExtraTemplateItemSummary>>('/extra/templates', params, signal);
}

export function getExtraTemplateDetailApi(id: number, signal?: AbortSignal) {
  return apiGet<ExtraTemplateDetail>(`/extra/templates/${id}`, undefined, signal);
}

export function createExtraTemplateApi(payload: ExtraTemplatePayload) {
  return apiPost<ExtraTemplateItemSummary, ExtraTemplatePayload>('/extra/templates', payload);
}

export function addExtraTemplateItemApi(templateId: number, payload: CreateExtraTemplateItemPayload) {
  return apiPost<ExtraTemplateItemNode, CreateExtraTemplateItemPayload>(
    `/extra/templates/${templateId}/items`,
    payload,
  );
}

export function deleteExtraTemplateApi(id: number) {
  return apiDelete(`/extra/templates/${id}`);
}

export function listExtraPeriodsApi(
  params: { academicYear?: string; educationLevel?: EducationLevel; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<ExtraPeriodItem>>('/extra/periods', params, signal);
}

export function createExtraPeriodApi(payload: CreateExtraPeriodPayload) {
  return apiPost<ExtraPeriodItem, CreateExtraPeriodPayload>('/extra/periods', payload);
}

export function listExtraWindowsApi(periodId: number, signal?: AbortSignal) {
  return apiGet<ExtraWindowItem[]>(`/extra/periods/${periodId}/windows`, undefined, signal);
}

export function createExtraWindowApi(payload: CreateExtraWindowPayload) {
  return apiPost<ExtraWindowItem, CreateExtraWindowPayload>('/extra/windows', payload);
}

export function toggleExtraWindowApi(id: number, enabled: boolean) {
  return apiPost<ExtraWindowItem>(`/extra/windows/${id}/toggle?enabled=${enabled}`);
}

export function listExtraApplicationsApi(
  params: { academicYear?: string; status?: string; scoreType?: string; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<ExtraApplicationListItem>>('/extra/applications', params, signal);
}

export function getExtraApplicationDetailApi(id: number, signal?: AbortSignal) {
  return apiGet<ExtraApplicationDetail>(`/extra/applications/${id}`, undefined, signal);
}

export function submitExtraApplicationApi(payload: SubmitExtraApplicationPayload) {
  return apiPost<ExtraApplicationDetail, SubmitExtraApplicationPayload>('/extra/applications', payload);
}

export function resubmitExtraApplicationApi(id: number, payload: SubmitExtraApplicationPayload) {
  return apiPut<ExtraApplicationDetail, SubmitExtraApplicationPayload>(
    `/extra/applications/${id}/resubmit`,
    payload,
  );
}

export function reviewExtraApplicationApi(id: number, payload: ReviewExtraApplicationPayload) {
  return apiPost<ExtraApplicationDetail, ReviewExtraApplicationPayload>(
    `/extra/applications/${id}/review`,
    payload,
  );
}

export function withdrawExtraApplicationApi(id: number, reason?: string) {
  const query = reason ? `?reason=${encodeURIComponent(reason)}` : '';
  return apiPost<ExtraApplicationDetail>(`/extra/applications/${id}/withdraw${query}`);
}
