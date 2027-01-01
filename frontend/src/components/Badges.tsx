// Status and priority badges. Each always shows a text label, with colour as an extra cue,
// so the meaning never depends on colour alone (accessibility).

import type { IncidentStatus, Priority, Role } from '../types/api'
import { PRIORITY_LABEL, ROLE_LABEL, STATUS_LABEL } from '../lib/format'

const STATUS_STYLE: Record<IncidentStatus, string> = {
  OPEN: 'bg-blue-50 text-blue-700 ring-blue-200',
  IN_PROGRESS: 'bg-amber-50 text-amber-800 ring-amber-200',
  PENDING: 'bg-violet-50 text-violet-700 ring-violet-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  CLOSED: 'bg-slate-100 text-slate-600 ring-slate-200',
}

const PRIORITY_STYLE: Record<Priority, { badge: string; dot: string }> = {
  CRITICAL: { badge: 'bg-red-50 text-red-700 ring-red-200', dot: 'bg-red-600' },
  HIGH: { badge: 'bg-orange-50 text-orange-700 ring-orange-200', dot: 'bg-orange-500' },
  MEDIUM: { badge: 'bg-yellow-50 text-yellow-800 ring-yellow-200', dot: 'bg-yellow-500' },
  LOW: { badge: 'bg-slate-50 text-slate-600 ring-slate-200', dot: 'bg-slate-400' },
}

const base = 'inline-flex items-center gap-1.5 whitespace-nowrap rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset'

export function StatusBadge({ status }: { status: IncidentStatus }) {
  return <span className={`${base} ${STATUS_STYLE[status]}`}>{STATUS_LABEL[status]}</span>
}

export function PriorityBadge({ priority }: { priority: Priority }) {
  const style = PRIORITY_STYLE[priority]
  return (
    <span className={`${base} ${style.badge}`}>
      <span aria-hidden className={`h-1.5 w-1.5 rounded-full ${style.dot}`} />
      {PRIORITY_LABEL[priority]}
    </span>
  )
}

export function RoleBadge({ role }: { role: Role }) {
  const style =
    role === 'ADMIN'
      ? 'bg-navy-900 text-white ring-navy-900'
      : role === 'AGENT'
        ? 'bg-blue-50 text-blue-700 ring-blue-200'
        : 'bg-slate-50 text-slate-600 ring-slate-200'
  return <span className={`${base} ${style}`}>{ROLE_LABEL[role]}</span>
}

export function InternalBadge() {
  return <span className={`${base} bg-amber-100 text-amber-900 ring-amber-300`}>Internal</span>
}
