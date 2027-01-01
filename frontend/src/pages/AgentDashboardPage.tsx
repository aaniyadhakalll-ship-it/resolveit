import { useState } from 'react'
import { incidentApi, type IncidentQuery } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { Card, PageHeader, StatCard } from '../components/Card'
import { EmptyState, ErrorAlert, Spinner } from '../components/Feedback'
import { Pagination } from '../components/Pagination'
import { TicketFilters } from '../components/TicketFilters'
import { TicketTable } from '../components/TicketTable'
import { useAsync } from '../lib/useAsync'

type View = 'queue' | 'mine' | 'unassigned' | 'all'

const VIEWS: { id: View; label: string }[] = [
  { id: 'queue', label: 'My queue' },
  { id: 'mine', label: 'Assigned to me' },
  { id: 'unassigned', label: 'Unassigned' },
  { id: 'all', label: 'All tickets' },
]

export function AgentDashboardPage() {
  const { user } = useAuth()
  const [view, setView] = useState<View>('queue')
  const [query, setQuery] = useState<IncidentQuery>({ activeOnly: true, sort: 'priority', page: 0, size: 20 })

  const viewFilter = (v: View): IncidentQuery => {
    switch (v) {
      case 'queue':
        return { queue: true }
      case 'mine':
        return { assigneeId: user!.id }
      case 'unassigned':
        return { unassigned: true }
      default:
        return {}
    }
  }

  const tickets = useAsync(
    () => incidentApi.search({ ...query, ...viewFilter(view) }),
    [JSON.stringify(query), view],
  )

  // Headline counts: each is a tiny search that only asks for the total.
  const stats = useAsync(async () => {
    const count = (q: IncidentQuery) => incidentApi.search({ ...q, size: 1 }).then((p) => p.totalElements)
    const [mine, unassigned, critical, pending] = await Promise.all([
      count({ assigneeId: user!.id, activeOnly: true }),
      count({ unassigned: true, activeOnly: true }),
      count({ priority: 'CRITICAL', activeOnly: true }),
      count({ assigneeId: user!.id, status: 'PENDING' }),
    ])
    return { mine, unassigned, critical, pending }
  }, [tickets.data])

  return (
    <>
      <PageHeader title="Agent queue" description="Most urgent first. Open a ticket to start work, reply, or resolve it." />

      <div className="mb-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatCard label="Assigned to me" value={stats.data?.mine ?? '—'} hint="Still needing work" />
        <StatCard label="Unassigned" value={stats.data?.unassigned ?? '—'} hint="Waiting for someone to pick up" />
        <StatCard label="Critical open" value={stats.data?.critical ?? '—'} tone={stats.data?.critical ? 'critical' : 'default'} hint="Across the whole team" />
        <StatCard label="My pending" value={stats.data?.pending ?? '—'} hint="Waiting on someone else" />
      </div>

      <Card>
        <div role="tablist" aria-label="Ticket views" className="mb-4 flex flex-wrap gap-1 rounded-lg bg-slate-100 p-1">
          {VIEWS.map((v) => (
            <button
              key={v.id}
              role="tab"
              type="button"
              aria-selected={view === v.id}
              onClick={() => {
                setView(v.id)
                setQuery({ ...query, page: 0 })
              }}
              className={`rounded-md px-3 py-1.5 text-sm font-medium ${
                view === v.id ? 'bg-white text-navy-900 shadow-sm' : 'text-navy-600 hover:text-navy-900'
              }`}
            >
              {v.label}
            </button>
          ))}
        </div>
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center">
          <div className="flex-1">
            <TicketFilters value={query} onChange={setQuery} />
          </div>
          <label className="flex items-center gap-2 text-sm text-navy-700">
            Sort
            <select
              value={query.sort}
              onChange={(e) => setQuery({ ...query, sort: e.target.value as IncidentQuery['sort'], page: 0 })}
              className="rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
            >
              <option value="priority">Most urgent</option>
              <option value="oldest">Oldest first</option>
              <option value="newest">Newest first</option>
              <option value="updated">Recently updated</option>
            </select>
          </label>
        </div>

        <div className="mt-4">
          {tickets.loading && !tickets.data && <Spinner label="Loading queue" />}
          <ErrorAlert error={tickets.error} onRetry={tickets.reload} />
          {tickets.data && tickets.data.content.length === 0 && (
            <EmptyState title="Nothing here" description="No tickets match this view and these filters." />
          )}
          {tickets.data && tickets.data.content.length > 0 && (
            <>
              <TicketTable tickets={tickets.data.content} showReporter showAssignee />
              <Pagination
                page={tickets.data.page}
                totalPages={tickets.data.totalPages}
                totalElements={tickets.data.totalElements}
                onChange={(page) => setQuery({ ...query, page })}
              />
            </>
          )}
        </div>
      </Card>
    </>
  )
}
