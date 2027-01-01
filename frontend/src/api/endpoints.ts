// One small, typed function per backend endpoint. Pages call these instead of writing URLs.

import { api } from './client'
import type {
  AuthResponse,
  Category,
  CategoryCount,
  CategoryKind,
  Comment,
  HistoryEntry,
  ImpactScope,
  IncidentDetail,
  IncidentStatus,
  IncidentSummary,
  Page,
  Priority,
  PriorityCount,
  ReportSummary,
  Role,
  Severity,
  TrendPoint,
  UserResponse,
  UserSummary,
} from '../types/api'

// ---------- auth & users ----------
export const authApi = {
  login: (email: string, password: string) =>
    api<AuthResponse>('/api/auth/login', { method: 'POST', body: { email, password } }),
  register: (fullName: string, email: string, password: string) =>
    api<AuthResponse>('/api/auth/register', { method: 'POST', body: { fullName, email, password } }),
  me: () => api<UserResponse>('/api/users/me'),
  assignable: () => api<UserSummary[]>('/api/users/assignable'),
}

// ---------- incidents ----------
export interface IncidentQuery {
  status?: IncidentStatus
  activeOnly?: boolean
  priority?: Priority
  categoryId?: number
  assigneeId?: number
  unassigned?: boolean
  queue?: boolean
  reportedByMe?: boolean
  q?: string
  sort?: 'newest' | 'oldest' | 'priority' | 'updated'
  page?: number
  size?: number
}

export interface CreateIncidentInput {
  title: string
  description: string
  categoryId: number
  severity: Severity
  impactScope: ImpactScope
}

export const incidentApi = {
  search: (query: IncidentQuery) =>
    api<Page<IncidentSummary>>('/api/incidents', { query: { ...query } }),
  get: (id: number) => api<IncidentDetail>(`/api/incidents/${id}`),
  create: (input: CreateIncidentInput) =>
    api<IncidentDetail>('/api/incidents', { method: 'POST', body: input }),
  changeStatus: (id: number, status: IncidentStatus, reason?: string, resolutionNote?: string) =>
    api<IncidentDetail>(`/api/incidents/${id}/status`, {
      method: 'PATCH',
      body: { status, reason, resolutionNote },
    }),
  changePriority: (id: number, priority: Priority, reason: string) =>
    api<IncidentDetail>(`/api/incidents/${id}/priority`, { method: 'PATCH', body: { priority, reason } }),
  assign: (id: number, assigneeId: number | null) =>
    api<IncidentDetail>(`/api/incidents/${id}/assignee`, { method: 'PUT', body: { assigneeId } }),
  comments: (id: number) => api<Comment[]>(`/api/incidents/${id}/comments`),
  addComment: (id: number, body: string, internal: boolean) =>
    api<Comment>(`/api/incidents/${id}/comments`, { method: 'POST', body: { body, internal } }),
  history: (id: number) => api<HistoryEntry[]>(`/api/incidents/${id}/history`),
}

// ---------- categories ----------
export const categoryApi = {
  listActive: () => api<Category[]>('/api/categories'),
  listAll: () => api<Category[]>('/api/admin/categories'),
  create: (name: string, description: string, kind: CategoryKind) =>
    api<Category>('/api/admin/categories', { method: 'POST', body: { name, description, kind } }),
  update: (id: number, changes: Partial<Pick<Category, 'name' | 'description' | 'kind' | 'active'>>) =>
    api<Category>(`/api/admin/categories/${id}`, { method: 'PATCH', body: changes }),
}

// ---------- admin users ----------
export const adminUserApi = {
  list: (query: { role?: Role; q?: string; page?: number; size?: number }) =>
    api<Page<UserResponse>>('/api/admin/users', { query: { ...query } }),
  update: (id: number, changes: { role?: Role; active?: boolean }) =>
    api<UserResponse>(`/api/admin/users/${id}`, { method: 'PATCH', body: changes }),
}

// ---------- reports ----------
export const reportApi = {
  summary: () => api<ReportSummary>('/api/reports/summary'),
  byPriority: (openOnly = false) => api<PriorityCount[]>('/api/reports/by-priority', { query: { openOnly } }),
  byCategory: (openOnly = false) => api<CategoryCount[]>('/api/reports/by-category', { query: { openOnly } }),
  trends: (from: string, to: string, interval: 'day' | 'week') =>
    api<TrendPoint[]>('/api/reports/trends', { query: { from, to, interval } }),
}
