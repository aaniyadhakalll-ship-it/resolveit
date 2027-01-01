// Turning API values into words people understand.

import type {
  CategoryKind,
  ImpactScope,
  IncidentStatus,
  Priority,
  Role,
  Severity,
} from '../types/api'

export const STATUS_LABEL: Record<IncidentStatus, string> = {
  OPEN: 'Open',
  IN_PROGRESS: 'In progress',
  PENDING: 'Pending',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
}

export const PRIORITY_LABEL: Record<Priority, string> = {
  CRITICAL: 'Critical',
  HIGH: 'High',
  MEDIUM: 'Medium',
  LOW: 'Low',
}

export const SEVERITY_LABEL: Record<Severity, string> = {
  MINOR: 'Minor',
  MAJOR: 'Major',
  BLOCKING: 'Blocking',
}

export const SEVERITY_HELP: Record<Severity, string> = {
  MINOR: "It's annoying, but I can still work",
  MAJOR: 'I can only do part of my work',
  BLOCKING: "I can't work at all",
}

export const SCOPE_LABEL: Record<ImpactScope, string> = {
  JUST_ME: 'Just me',
  MY_TEAM: 'My team',
  MULTIPLE_TEAMS: 'Several teams',
  WHOLE_COMPANY: 'The whole company',
}

export const ROLE_LABEL: Record<Role, string> = {
  EMPLOYEE: 'Employee',
  AGENT: 'IT Support Agent',
  ADMIN: 'Administrator',
}

export const KIND_LABEL: Record<CategoryKind, string> = {
  HARDWARE: 'Hardware',
  SOFTWARE: 'Software',
  NETWORK: 'Network',
  ACCOUNT_ACCESS: 'Account access',
  SECURITY: 'Security',
  SYSTEM_OUTAGE: 'System outage',
  OTHER: 'Other',
}

export const PRIORITIES: Priority[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']
export const STATUSES: IncidentStatus[] = ['OPEN', 'IN_PROGRESS', 'PENDING', 'RESOLVED', 'CLOSED']

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })
const shortDate = new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' })
const relative = new Intl.RelativeTimeFormat(undefined, { numeric: 'auto' })

export function formatDateTime(iso?: string): string {
  return iso ? dateTime.format(new Date(iso)) : '—'
}

export function formatShortDate(iso: string): string {
  // Dates like "2027-01-05" have no time; parse them as local dates, not UTC midnight.
  const [y, m, d] = iso.split('-').map(Number)
  return shortDate.format(new Date(y, m - 1, d))
}

/** "3 hours ago", "yesterday", ... */
export function timeAgo(iso: string): string {
  const seconds = Math.round((new Date(iso).getTime() - Date.now()) / 1000)
  const units: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31536000],
    ['month', 2592000],
    ['week', 604800],
    ['day', 86400],
    ['hour', 3600],
    ['minute', 60],
  ]
  for (const [unit, size] of units) {
    if (Math.abs(seconds) >= size) return relative.format(Math.round(seconds / size), unit)
  }
  return 'just now'
}

export function formatHours(hours?: number): string {
  if (hours === undefined || hours === null) return '—'
  if (hours < 1) return `${Math.round(hours * 60)} min`
  if (hours < 48) return `${hours.toFixed(1)} h`
  return `${(hours / 24).toFixed(1)} days`
}

/** Today as yyyy-mm-dd in the user's own time zone. */
export function isoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}
