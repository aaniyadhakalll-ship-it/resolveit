// TypeScript types that mirror the backend's DTOs (the JSON the API sends and receives).
// If the backend changes a DTO, update the matching type here and the compiler will point
// at every place in the UI that needs to change.

export type Role = 'EMPLOYEE' | 'AGENT' | 'ADMIN'
export type IncidentStatus = 'OPEN' | 'IN_PROGRESS' | 'PENDING' | 'RESOLVED' | 'CLOSED'
export type Priority = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW'
export type Severity = 'MINOR' | 'MAJOR' | 'BLOCKING'
export type ImpactScope = 'JUST_ME' | 'MY_TEAM' | 'MULTIPLE_TEAMS' | 'WHOLE_COMPANY'
export type PrioritySource = 'ENGINE' | 'MANUAL'
export type CategoryKind =
  | 'HARDWARE'
  | 'SOFTWARE'
  | 'NETWORK'
  | 'ACCOUNT_ACCESS'
  | 'SECURITY'
  | 'SYSTEM_OUTAGE'
  | 'OTHER'
export type HistoryEventType =
  | 'CREATED'
  | 'STATUS_CHANGED'
  | 'PRIORITY_CHANGED'
  | 'ASSIGNMENT_CHANGED'
  | 'RESOLUTION_ADDED'

export interface FieldError {
  field: string
  message: string
}

export interface UserResponse {
  id: number
  email: string
  fullName: string
  role: Role
  active: boolean
  createdAt: string
}

export interface UserSummary {
  id: number
  fullName: string
  role: Role
}

export interface AuthResponse {
  token: string
  expiresAt: string
  user: UserResponse
}

export interface Category {
  id: number
  name: string
  description?: string
  kind: CategoryKind
  active: boolean
}

export interface IncidentSummary {
  id: number
  title: string
  status: IncidentStatus
  priority: Priority
  severity: Severity
  impactScope: ImpactScope
  categoryName: string
  reporter: UserSummary
  assignee?: UserSummary
  createdAt: string
  updatedAt: string
}

export interface Permissions {
  canComment: boolean
  canAddInternalNote: boolean
  canChangePriority: boolean
  canAssign: boolean
}

export interface IncidentDetail {
  id: number
  title: string
  description: string
  status: IncidentStatus
  priority: Priority
  prioritySource: PrioritySource
  enginePriority?: Priority
  classificationRule?: string
  severity: Severity
  impactScope: ImpactScope
  categoryId: number
  categoryName: string
  reporter: UserSummary
  assignee?: UserSummary
  resolutionNote?: string
  createdAt: string
  updatedAt: string
  resolvedAt?: string
  closedAt?: string
  allowedTransitions: IncidentStatus[]
  permissions: Permissions
}

export interface Comment {
  id: number
  author: UserSummary
  body: string
  internal: boolean
  createdAt: string
}

export interface HistoryEntry {
  id: number
  eventType: HistoryEventType
  fieldName?: string
  oldValue?: string
  newValue?: string
  reason?: string
  internal: boolean
  actor: UserSummary
  createdAt: string
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ReportSummary {
  totalIncidents: number
  openIncidents: number
  unassignedOpenIncidents: number
  criticalIncidents: number
  criticalOpenIncidents: number
  resolvedIncidents: number
  averageResolutionHours?: number
  manualPriorityOverrides: number
}

export interface PriorityCount {
  priority: Priority
  count: number
}

export interface CategoryCount {
  categoryId: number
  categoryName: string
  kind: CategoryKind
  count: number
}

export interface TrendPoint {
  periodStart: string
  created: number
  resolved: number
}
