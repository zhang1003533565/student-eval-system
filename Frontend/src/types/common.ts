export type RoleCode = 'ADMIN' | 'TEACHER' | 'COMMITTEE' | 'STUDENT';

export type EducationLevel = 'UNDERGRAD' | 'MASTER' | 'PHD';

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

export interface PageResponse<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}
