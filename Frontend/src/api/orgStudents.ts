import { apiDelete, apiGet, apiPost, apiPut } from '@/api/httpClient';
import type { EducationLevel, PageResponse, RoleCode } from '@/types/common';

export interface OrgCollegeItem {
  id: number;
  name: string;
  status: string;
  createdAt: string;
}

export interface OrgCollegePayload {
  name: string;
  status?: string;
}

export interface OrgMajorItem {
  id: number;
  collegeId: number;
  collegeName: string;
  name: string;
  status: string;
  createdAt: string;
}

export interface OrgMajorPayload {
  collegeId: number;
  name: string;
  status?: string;
}

export interface OrgGradeItem {
  id: number;
  name: string;
  status: string;
  createdAt: string;
}

export interface OrgGradePayload {
  name: string;
  status?: string;
}

export interface OrgClassItem {
  id: number;
  collegeId: number;
  collegeName: string;
  majorId: number;
  majorName: string;
  teacherId: number | null;
  teacherName: string | null;
  name: string;
  grade: string;
  educationLevel: EducationLevel;
  status: string;
  createdAt: string;
}

export interface OrgClassPayload {
  collegeId: number;
  majorId: number;
  teacherId?: number | null;
  name: string;
  grade: string;
  educationLevel: EducationLevel;
  status?: string;
}

export interface OrgStudentListItem {
  id: number;
  userId: number;
  studentNo: string;
  name: string;
  classId: number;
  className: string;
  grade: string;
  teacherId: number | null;
  teacherName: string | null;
  advisorId: number | null;
  advisorName: string | null;
  educationLevel: EducationLevel;
  phone: string | null;
  createdAt: string;
}

export interface CreateOrgStudentPayload {
  studentNo: string;
  name: string;
  classId: number;
  teacherId?: number | null;
  advisorId?: number | null;
  educationLevel?: EducationLevel;
  phone?: string;
  accountRole?: RoleCode;
  initialPassword?: string;
}

export interface UpdateOrgStudentPayload {
  name: string;
  classId: number;
  teacherId?: number | null;
  advisorId?: number | null;
  educationLevel: EducationLevel;
  phone?: string;
}

export function listCollegesApi(
  params: { keyword?: string; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<OrgCollegeItem>>('/org/colleges', params, signal);
}

export function createCollegeApi(payload: OrgCollegePayload) {
  return apiPost<OrgCollegeItem, OrgCollegePayload>('/org/colleges', payload);
}

export function updateCollegeApi(id: number, payload: OrgCollegePayload) {
  return apiPut<OrgCollegeItem, OrgCollegePayload>(`/org/colleges/${id}`, payload);
}

export function deleteCollegeApi(id: number) {
  return apiDelete(`/org/colleges/${id}`);
}

export function listMajorsApi(
  params: { collegeId?: number; page: number; size: number },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<OrgMajorItem>>('/org/majors', params, signal);
}

export function createMajorApi(payload: OrgMajorPayload) {
  return apiPost<OrgMajorItem, OrgMajorPayload>('/org/majors', payload);
}

export function updateMajorApi(id: number, payload: OrgMajorPayload) {
  return apiPut<OrgMajorItem, OrgMajorPayload>(`/org/majors/${id}`, payload);
}

export function deleteMajorApi(id: number) {
  return apiDelete(`/org/majors/${id}`);
}

export function listGradesApi(params: { page: number; size: number }, signal?: AbortSignal) {
  return apiGet<PageResponse<OrgGradeItem>>('/org/grades', params, signal);
}

export function createGradeApi(payload: OrgGradePayload) {
  return apiPost<OrgGradeItem, OrgGradePayload>('/org/grades', payload);
}

export function updateGradeApi(id: number, payload: OrgGradePayload) {
  return apiPut<OrgGradeItem, OrgGradePayload>(`/org/grades/${id}`, payload);
}

export function deleteGradeApi(id: number) {
  return apiDelete(`/org/grades/${id}`);
}

export function listClassesApi(
  params: {
    collegeId?: number;
    majorId?: number;
    grade?: string;
    educationLevel?: EducationLevel;
    keyword?: string;
    page: number;
    size: number;
  },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<OrgClassItem>>('/org/classes', params, signal);
}

export function createClassApi(payload: OrgClassPayload) {
  return apiPost<OrgClassItem, OrgClassPayload>('/org/classes', payload);
}

export function updateClassApi(id: number, payload: OrgClassPayload) {
  return apiPut<OrgClassItem, OrgClassPayload>(`/org/classes/${id}`, payload);
}

export function deleteClassApi(id: number) {
  return apiDelete(`/org/classes/${id}`);
}

export function listStudentsApi(
  params: {
    classId?: number;
    educationLevel?: EducationLevel;
    keyword?: string;
    page: number;
    size: number;
  },
  signal?: AbortSignal,
) {
  return apiGet<PageResponse<OrgStudentListItem>>('/org/students', params, signal);
}

export function createStudentApi(payload: CreateOrgStudentPayload) {
  return apiPost<OrgStudentListItem, CreateOrgStudentPayload>('/org/students', payload);
}

export function updateStudentApi(id: number, payload: UpdateOrgStudentPayload) {
  return apiPut<OrgStudentListItem, UpdateOrgStudentPayload>(`/org/students/${id}`, payload);
}

export function deleteStudentApi(id: number) {
  return apiDelete(`/org/students/${id}`);
}
