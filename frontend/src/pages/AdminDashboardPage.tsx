import { Link } from 'react-router-dom'
import { incidentApi, reportApi } from '../api/endpoints'
import { Card, PageHeader, StatCard } from '../components/Card'
import { EmptyState, ErrorAlert, Spinner } from '../components/Feedback'
import { HorizontalBarChart, SimpleBarChart } from '../components/charts'
import { TicketTable } from '../components/TicketTable'
import { formatHours, PRIORITY_LABEL } from '../lib/format'
import { useAsync } from '../lib/useAsync'

export function AdminDashboardPage() {
  const data = useAsync(async () => {
    const [summary, byPriority, byCategory, critical] = await Promise.all([
      reportApi.summary(),
      reportApi.byPriority(true),
      reportApi.byCategory(true),
      incidentApi.search({ priority: 'CRITICAL', activeOnly: true, sort: 'oldest', size: 5 }),
    ])
    return { summary, byPriority, byCategory, critical }
  }, [])

  if (data.loading && !data.data) return <Spinner label="Loading dashboard" />
  if (data.error) return <ErrorAlert error={data.error} onRetry={data.reload} />
  const { summary, byPriority, byCategory, critical } = data.data!

  const priorityData = byPriority.map((p) => ({ name: PRIORITY_LABEL[p.priority], tickets: p.count }))
  const categoryData = byCategory.filter((c) => c.count > 0).map((c) => ({ name: c.categoryName, tickets: c.count }))

  return (
    <>
      <PageHeader
        title="Admin dashboard"
        description="How the IT team is doing right now."
        actions={<Link to="/admin/reports" className="text-sm font-medium text-blue-700 hover:underline">Full reports →</Link>}
      />

      <div className="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-6">
        <StatCard label="Total incidents" value={summary.totalIncidents} />
        <StatCard label="Open" value={summary.openIncidents} hint={`${summary.unassignedOpenIncidents} unassigned`} />
        <StatCard
          label="Critical open"
          value={summary.criticalOpenIncidents}
          tone={summary.criticalOpenIncidents > 0 ? 'critical' : 'default'}
          hint={`${summary.criticalIncidents} critical all-time`}
        />
        <StatCard label="Resolved" value={summary.resolvedIncidents} tone="good" />
        <StatCard label="Avg. resolution" value={formatHours(summary.averageResolutionHours)} hint="From report to fix" />
        <StatCard label="Priority overrides" value={summary.manualPriorityOverrides} hint="Changed by staff after the engine" />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <Card title="Open tickets by priority">
          {summary.openIncidents === 0 ? (
            <p className="text-sm text-navy-500">No open tickets.</p>
          ) : (
            <SimpleBarChart data={priorityData} xKey="name" yKey="tickets" valueLabel="Open tickets" />
          )}
        </Card>
        <Card title="Open tickets by category">
          {categoryData.length === 0 ? (
            <p className="text-sm text-navy-500">No open tickets.</p>
          ) : (
            <HorizontalBarChart data={categoryData} labelKey="name" valueKey="tickets" valueLabel="Open tickets" />
          )}
        </Card>
      </div>

      <Card title="Critical tickets needing attention (oldest first)" className="mt-6">
        {critical.content.length === 0 ? (
          <EmptyState title="No open critical tickets" description="Nice. Nothing is on fire right now." />
        ) : (
          <TicketTable tickets={critical.content} showReporter showAssignee />
        )}
      </Card>
    </>
  )
}
