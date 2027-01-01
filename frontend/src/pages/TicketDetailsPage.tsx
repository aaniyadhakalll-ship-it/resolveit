import { useState, type FormEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { authApi, incidentApi } from '../api/endpoints'
import { errorMessage } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { InternalBadge, PriorityBadge, RoleBadge, StatusBadge } from '../components/Badges'
import { Button } from '../components/Button'
import { Card } from '../components/Card'
import { EmptyState, ErrorAlert, Spinner, SuccessAlert } from '../components/Feedback'
import { Select, TextArea, TextInput } from '../components/Form'
import {
  formatDateTime,
  PRIORITIES,
  PRIORITY_LABEL,
  SCOPE_LABEL,
  SEVERITY_LABEL,
  STATUS_LABEL,
  timeAgo,
} from '../lib/format'
import { useAsync } from '../lib/useAsync'
import type { Comment, HistoryEntry, IncidentDetail, IncidentStatus, Priority } from '../types/api'

// How each status change appears in the UI. The server decides which ones are allowed
// (allowedTransitions) and re-checks every request; this only provides labels and inputs.
interface TransitionUi {
  label: string
  input?: 'reason' | 'note'
  inputLabel?: string
  variant?: 'primary' | 'secondary' | 'danger'
}

function transitionUi(from: IncidentStatus, to: IncidentStatus, isReporter: boolean): TransitionUi {
  switch (`${from}>${to}`) {
    case 'OPEN>IN_PROGRESS':
      return { label: 'Start work' }
    case 'IN_PROGRESS>PENDING':
      return { label: 'Put on hold', input: 'reason', inputLabel: 'What are you waiting for?', variant: 'secondary' }
    case 'PENDING>IN_PROGRESS':
      return { label: 'Resume work' }
    case 'IN_PROGRESS>RESOLVED':
      return { label: 'Resolve', input: 'note', inputLabel: 'Resolution note: what was wrong and how it was fixed' }
    case 'RESOLVED>CLOSED':
      return { label: isReporter ? 'Yes, it’s fixed: close ticket' : 'Close ticket' }
    case 'RESOLVED>IN_PROGRESS':
      return { label: isReporter ? 'Still not working: reopen' : 'Reopen', input: 'reason', inputLabel: 'What is still wrong?', variant: 'secondary' }
    case 'OPEN>CLOSED':
      return { label: 'Close as duplicate / invalid', input: 'reason', inputLabel: 'Why is this being closed?', variant: 'danger' }
    default:
      return { label: `Move to ${STATUS_LABEL[to]}`, variant: 'secondary' }
  }
}

export function TicketDetailsPage() {
  const { id } = useParams()
  const ticketId = Number(id)
  const location = useLocation()
  const { user } = useAuth()
  const justCreated = (location.state as { justCreated?: boolean } | null)?.justCreated

  const detail = useAsync(() => incidentApi.get(ticketId), [ticketId])
  const comments = useAsync(() => incidentApi.comments(ticketId), [ticketId])
  const history = useAsync(() => incidentApi.history(ticketId), [ticketId])
  const [tab, setTab] = useState<'conversation' | 'activity'>('conversation')

  if (detail.loading && !detail.data) return <Spinner label="Loading ticket" />
  if (detail.error && !detail.data) {
    return (
      <EmptyState
        title="Ticket not found"
        description={errorMessage(detail.error)}
        action={<Link to="/" className="text-sm font-medium text-blue-700 hover:underline">Back to my tickets</Link>}
      />
    )
  }
  const ticket = detail.data!
  const isReporter = user?.id === ticket.reporter.id

  /** After any change: show the fresh ticket and refresh the activity log. */
  const onUpdated = (updated: IncidentDetail) => {
    detail.setData(updated)
    history.reload()
  }

  return (
    <div className="space-y-6">
      {justCreated && (
        <SuccessAlert>
          Ticket #{ticket.id} submitted. It has been given <strong>{PRIORITY_LABEL[ticket.priority]}</strong> priority, and IT
          will pick it up from here. You'll see every update on this page.
        </SuccessAlert>
      )}

      <div>
        <Link to={user?.role === 'EMPLOYEE' ? '/my-tickets' : '/agent'} className="text-sm text-blue-700 hover:underline">
          ← Back to tickets
        </Link>
        <div className="mt-2 flex flex-wrap items-center gap-3">
          <h1 className="text-2xl font-semibold tracking-tight text-navy-900">{ticket.title}</h1>
          <span className="text-navy-500">#{ticket.id}</span>
        </div>
        <div className="mt-2 flex flex-wrap items-center gap-2">
          <StatusBadge status={ticket.status} />
          <PriorityBadge priority={ticket.priority} />
          <span className="text-sm text-navy-600">
            Reported by {ticket.reporter.fullName} · {timeAgo(ticket.createdAt)}
          </span>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Card title="Description">
            <p className="whitespace-pre-wrap text-sm leading-relaxed text-navy-800">{ticket.description}</p>
          </Card>

          {ticket.resolutionNote && (
            <Card title="Resolution" className="border-emerald-200">
              <p className="whitespace-pre-wrap text-sm leading-relaxed text-navy-800">{ticket.resolutionNote}</p>
              {ticket.resolvedAt && <p className="mt-2 text-xs text-navy-500">Resolved {formatDateTime(ticket.resolvedAt)}</p>}
            </Card>
          )}

          <Card>
            <div role="tablist" aria-label="Ticket sections" className="mb-4 flex gap-1 border-b border-slate-200">
              {(['conversation', 'activity'] as const).map((t) => (
                <button
                  key={t}
                  role="tab"
                  type="button"
                  aria-selected={tab === t}
                  onClick={() => setTab(t)}
                  className={`-mb-px border-b-2 px-3 py-2 text-sm font-medium ${
                    tab === t ? 'border-blue-600 text-blue-700' : 'border-transparent text-navy-600 hover:text-navy-900'
                  }`}
                >
                  {t === 'conversation' ? `Conversation (${comments.data?.length ?? 0})` : 'Activity'}
                </button>
              ))}
            </div>
            {tab === 'conversation' ? (
              <Conversation
                ticket={ticket}
                comments={comments.data}
                loading={comments.loading}
                error={comments.error}
                onAdded={(c) => comments.setData([...(comments.data ?? []), c])}
              />
            ) : (
              <Activity entries={history.data} loading={history.loading} error={history.error} />
            )}
          </Card>
        </div>

        <div className="space-y-6">
          <ActionsPanel ticket={ticket} isReporter={isReporter} onUpdated={onUpdated} />
          <DetailsPanel ticket={ticket} />
        </div>
      </div>
    </div>
  )
}

// ------------------------------------------------------------------ details

function DetailsPanel({ ticket }: { ticket: IncidentDetail }) {
  const rows: [string, React.ReactNode][] = [
    ['Category', ticket.categoryName],
    ['Severity', SEVERITY_LABEL[ticket.severity]],
    ['Affects', SCOPE_LABEL[ticket.impactScope]],
    ['Assignee', ticket.assignee?.fullName ?? <span className="italic text-navy-500">Unassigned</span>],
    ['Created', formatDateTime(ticket.createdAt)],
    ['Last updated', formatDateTime(ticket.updatedAt)],
  ]
  if (ticket.closedAt) rows.push(['Closed', formatDateTime(ticket.closedAt)])
  if (ticket.classificationRule) {
    rows.push([
      'Priority source',
      ticket.prioritySource === 'ENGINE'
        ? `Engine rule ${ticket.classificationRule}`
        : `Set manually (engine suggested ${PRIORITY_LABEL[ticket.enginePriority!]} via ${ticket.classificationRule})`,
    ])
  }
  return (
    <Card title="Details">
      <dl className="space-y-3 text-sm">
        {rows.map(([label, value]) => (
          <div key={label} className="grid grid-cols-3 gap-2">
            <dt className="text-navy-500">{label}</dt>
            <dd className="col-span-2 text-navy-900">{value}</dd>
          </div>
        ))}
      </dl>
    </Card>
  )
}

// ------------------------------------------------------------------ actions

function ActionsPanel({ ticket, isReporter, onUpdated }: {
  ticket: IncidentDetail
  isReporter: boolean
  onUpdated: (t: IncidentDetail) => void
}) {
  const { permissions, allowedTransitions } = ticket
  const hasAnything = allowedTransitions.length > 0 || permissions.canAssign || permissions.canChangePriority
  if (!hasAnything) {
    return (
      <Card title="What happens next">
        <p className="text-sm text-navy-600">
          {ticket.status === 'CLOSED'
            ? 'This ticket is closed. If the problem comes back, please report a new issue.'
            : 'IT will update this ticket as they work on it. You can add details in the conversation at any time.'}
        </p>
      </Card>
    )
  }
  return (
    <Card title="Actions">
      <div className="space-y-6">
        {allowedTransitions.length > 0 && (
          <StatusActions ticket={ticket} isReporter={isReporter} onUpdated={onUpdated} />
        )}
        {permissions.canAssign && <AssignControl ticket={ticket} onUpdated={onUpdated} />}
        {permissions.canChangePriority && <PriorityControl ticket={ticket} onUpdated={onUpdated} />}
      </div>
    </Card>
  )
}

function StatusActions({ ticket, isReporter, onUpdated }: {
  ticket: IncidentDetail
  isReporter: boolean
  onUpdated: (t: IncidentDetail) => void
}) {
  const [pending, setPending] = useState<IncidentStatus | null>(null)
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const run = async (to: IncidentStatus, input?: 'reason' | 'note') => {
    setBusy(true)
    setError(null)
    try {
      const updated = await incidentApi.changeStatus(
        ticket.id,
        to,
        input === 'reason' ? text : undefined,
        input === 'note' ? text : undefined,
      )
      setPending(null)
      setText('')
      onUpdated(updated)
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  const active = pending ? transitionUi(ticket.status, pending, isReporter) : null

  return (
    <div>
      <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-navy-500">Status</h3>
      <ErrorAlert error={error} />
      {!pending && (
        <div className="flex flex-col gap-2">
          {ticket.allowedTransitions.map((to) => {
            const ui = transitionUi(ticket.status, to, isReporter)
            return (
              <Button
                key={to}
                variant={ui.variant ?? 'primary'}
                busy={busy}
                onClick={() => (ui.input ? setPending(to) : run(to))}
              >
                {ui.label}
              </Button>
            )
          })}
        </div>
      )}
      {pending && active && (
        <form
          className="space-y-3"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            run(pending, active.input)
          }}
        >
          <TextArea label={active.inputLabel ?? 'Reason'} rows={4} value={text} onChange={(e) => setText(e.target.value)} autoFocus />
          <div className="flex gap-2">
            <Button type="submit" variant={active.variant === 'danger' ? 'danger' : 'primary'} busy={busy} disabled={!text.trim()}>
              {active.label}
            </Button>
            <Button type="button" variant="ghost" onClick={() => { setPending(null); setText(''); setError(null) }}>
              Cancel
            </Button>
          </div>
        </form>
      )}
    </div>
  )
}

function AssignControl({ ticket, onUpdated }: { ticket: IncidentDetail; onUpdated: (t: IncidentDetail) => void }) {
  const { user } = useAuth()
  const people = useAsync(() => authApi.assignable(), [])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const assign = async (assigneeId: number | null) => {
    setBusy(true)
    setError(null)
    try {
      onUpdated(await incidentApi.assign(ticket.id, assigneeId))
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-2">
      <ErrorAlert error={error ?? people.error} />
      <Select
        label="Assignee"
        value={ticket.assignee?.id ?? ''}
        disabled={busy || !people.data}
        onChange={(e) => assign(e.target.value ? Number(e.target.value) : null)}
      >
        <option value="">Unassigned</option>
        {people.data?.map((p) => (
          <option key={p.id} value={p.id}>
            {p.fullName}
          </option>
        ))}
      </Select>
      {ticket.assignee?.id !== user?.id && (
        <Button variant="secondary" size="sm" busy={busy} onClick={() => assign(user!.id)}>
          Assign to me
        </Button>
      )}
    </div>
  )
}

function PriorityControl({ ticket, onUpdated }: { ticket: IncidentDetail; onUpdated: (t: IncidentDetail) => void }) {
  const [priority, setPriority] = useState<Priority>(ticket.priority)
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const save = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      onUpdated(await incidentApi.changePriority(ticket.id, priority, reason))
      setReason('')
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  const changed = priority !== ticket.priority
  return (
    <form onSubmit={save} className="space-y-2">
      <ErrorAlert error={error} />
      <Select label="Priority" value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
        {PRIORITIES.map((p) => (
          <option key={p} value={p}>
            {PRIORITY_LABEL[p]}
          </option>
        ))}
      </Select>
      {changed && (
        <>
          <TextInput label="Reason for change" value={reason} onChange={(e) => setReason(e.target.value)} hint="Visible to IT staff only" />
          <Button type="submit" size="sm" busy={busy} disabled={!reason.trim()}>
            Save priority
          </Button>
        </>
      )}
    </form>
  )
}

// ------------------------------------------------------------------ conversation

function Conversation({ ticket, comments, loading, error, onAdded }: {
  ticket: IncidentDetail
  comments?: Comment[]
  loading: boolean
  error: unknown
  onAdded: (c: Comment) => void
}) {
  const [body, setBody] = useState('')
  const [internal, setInternal] = useState(false)
  const [busy, setBusy] = useState(false)
  const [postError, setPostError] = useState<unknown>(null)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setPostError(null)
    try {
      onAdded(await incidentApi.addComment(ticket.id, body, internal))
      setBody('')
      setInternal(false)
    } catch (err) {
      setPostError(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-4">
      {loading && !comments && <Spinner label="Loading conversation" />}
      <ErrorAlert error={error} />
      {comments && comments.length === 0 && <p className="text-sm text-navy-500">No messages yet.</p>}
      <ol className="space-y-3">
        {comments?.map((c) => (
          <li
            key={c.id}
            className={`rounded-lg border p-3 ${c.internal ? 'border-amber-200 bg-amber-50' : 'border-slate-200 bg-white'}`}
          >
            <div className="mb-1 flex flex-wrap items-center gap-2 text-xs">
              <span className="font-semibold text-navy-900">{c.author.fullName}</span>
              {c.author.role !== 'EMPLOYEE' && <RoleBadge role={c.author.role} />}
              {c.internal && <InternalBadge />}
              <span className="text-navy-500" title={formatDateTime(c.createdAt)}>{timeAgo(c.createdAt)}</span>
            </div>
            <p className="whitespace-pre-wrap text-sm text-navy-800">{c.body}</p>
          </li>
        ))}
      </ol>

      {ticket.permissions.canComment && (
        <form onSubmit={submit} className="space-y-2 border-t border-slate-100 pt-4">
          <ErrorAlert error={postError} />
          <TextArea
            label={internal ? 'Internal note (IT staff only)' : 'Add a message'}
            rows={3}
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={5000}
          />
          <div className="flex flex-wrap items-center justify-between gap-3">
            {ticket.permissions.canAddInternalNote ? (
              <label className="flex items-center gap-2 text-sm text-navy-700">
                <input type="checkbox" checked={internal} onChange={(e) => setInternal(e.target.checked)} className="h-4 w-4 rounded border-slate-300" />
                Internal note: hide from the employee
              </label>
            ) : (
              <span />
            )}
            <Button type="submit" busy={busy} disabled={!body.trim()}>
              {internal ? 'Add internal note' : 'Send message'}
            </Button>
          </div>
        </form>
      )}
    </div>
  )
}

// ------------------------------------------------------------------ activity

function describe(e: HistoryEntry): string {
  switch (e.eventType) {
    case 'CREATED':
      return `created the ticket (priority ${label(e.newValue)})`
    case 'STATUS_CHANGED':
      return `changed status from ${label(e.oldValue)} to ${label(e.newValue)}`
    case 'PRIORITY_CHANGED':
      return `changed priority from ${label(e.oldValue)} to ${label(e.newValue)}`
    case 'ASSIGNMENT_CHANGED':
      return e.newValue ? `assigned the ticket to ${e.newValue}` : `unassigned the ticket (was ${e.oldValue})`
    case 'RESOLUTION_ADDED':
      return 'added a resolution note'
  }
}

function label(value?: string): string {
  if (!value) return '—'
  return (STATUS_LABEL as Record<string, string>)[value] ?? (PRIORITY_LABEL as Record<string, string>)[value] ?? value
}

function Activity({ entries, loading, error }: { entries?: HistoryEntry[]; loading: boolean; error: unknown }) {
  if (loading && !entries) return <Spinner label="Loading activity" />
  if (error) return <ErrorAlert error={error} />
  if (!entries?.length) return <p className="text-sm text-navy-500">No activity yet.</p>
  return (
    <ol className="relative space-y-4 border-l border-slate-200 pl-5">
      {entries.map((e) => (
        <li key={e.id} className="relative">
          <span className="absolute -left-[25px] top-1.5 h-2.5 w-2.5 rounded-full bg-blue-600 ring-4 ring-white" aria-hidden />
          <p className="text-sm text-navy-800">
            <span className="font-medium text-navy-900">{e.actor.fullName}</span> {describe(e)}
            {e.internal && <span className="ml-2 align-middle"><InternalBadge /></span>}
          </p>
          {e.reason && <p className="mt-0.5 text-sm text-navy-600">“{e.reason}”</p>}
          <p className="mt-0.5 text-xs text-navy-500">{formatDateTime(e.createdAt)}</p>
        </li>
      ))}
    </ol>
  )
}
