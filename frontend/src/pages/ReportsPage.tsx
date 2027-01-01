import { useState } from 'react'
import { reportApi } from '../api/endpoints'
import { Card, PageHeader } from '../components/Card'
import { ErrorAlert, Spinner } from '../components/Feedback'
import { SERIES, TrendLineChart } from '../components/charts'
import { formatShortDate, isoDate, KIND_LABEL, PRIORITY_LABEL } from '../lib/format'
import { useAsync } from '../lib/useAsync'

function daysAgo(n: number): string {
  const d = new Date()
  d.setDate(d.getDate() - n)
  return isoDate(d)
}

export function ReportsPage() {
  const [from, setFrom] = useState(daysAgo(29))
  const [to, setTo] = useState(isoDate(new Date()))
  const [interval, setInterval] = useState<'day' | 'week'>('day')
  const [openOnly, setOpenOnly] = useState(false)
  const [showTable, setShowTable] = useState(false)

  const trends = useAsync(() => reportApi.trends(from, to, interval), [from, to, interval])
  const breakdowns = useAsync(
    () => Promise.all([reportApi.byPriority(openOnly), reportApi.byCategory(openOnly)]),
    [openOnly],
  )

  const trendData = trends.data?.map((p) => ({ ...p, label: formatShortDate(p.periodStart) })) ?? []
  const totals = trendData.reduce((acc, p) => ({ created: acc.created + p.created, resolved: acc.resolved + p.resolved }), { created: 0, resolved: 0 })

  const inputClass = 'rounded-lg border border-slate-300 px-2 py-1.5 text-sm'

  return (
    <>
      <PageHeader title="Reports" description="Ticket volume over time and where the work is coming from." />

      <Card
        title="Created vs resolved"
        actions={
          <div className="flex flex-wrap items-center gap-2 text-sm text-navy-700">
            <label className="flex items-center gap-1">From <input type="date" className={inputClass} value={from} max={to} onChange={(e) => e.target.value && setFrom(e.target.value)} /></label>
            <label className="flex items-center gap-1">To <input type="date" className={inputClass} value={to} min={from} onChange={(e) => e.target.value && setTo(e.target.value)} /></label>
            <label className="flex items-center gap-1">
              Group by
              <select className={inputClass} value={interval} onChange={(e) => setInterval(e.target.value as 'day' | 'week')}>
                <option value="day">Day</option>
                <option value="week">Week</option>
              </select>
            </label>
            <button type="button" onClick={() => setShowTable((s) => !s)} className="rounded-lg px-2 py-1.5 font-medium text-blue-700 hover:bg-blue-50">
              {showTable ? 'Show chart' : 'Show table'}
            </button>
          </div>
        }
      >
        {trends.loading && !trends.data && <Spinner label="Loading trend" />}
        <ErrorAlert error={trends.error} onRetry={trends.reload} />
        {trends.data && (
          <>
            <p className="mb-3 text-sm text-navy-600">
              {totals.created} created and {totals.resolved} resolved in this period.
            </p>
            {showTable ? (
              <div className="max-h-96 overflow-auto">
                <table className="min-w-full text-left text-sm">
                  <thead className="sticky top-0 bg-white text-xs uppercase tracking-wide text-navy-500">
                    <tr><th scope="col" className="py-2">{interval === 'week' ? 'Week of' : 'Day'}</th><th scope="col" className="py-2 text-right">Created</th><th scope="col" className="py-2 text-right">Resolved</th></tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {trendData.map((p) => (
                      <tr key={p.periodStart}><td className="py-1.5">{p.label}</td><td className="py-1.5 text-right tabular-nums">{p.created}</td><td className="py-1.5 text-right tabular-nums">{p.resolved}</td></tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <TrendLineChart
                data={trendData}
                xKey="label"
                series={[
                  { key: 'created', label: 'Created', color: SERIES.blue },
                  { key: 'resolved', label: 'Resolved', color: SERIES.orange },
                ]}
              />
            )}
          </>
        )}
      </Card>

      <div className="mt-6 flex items-center justify-end">
        <label className="flex items-center gap-2 text-sm text-navy-700">
          <input type="checkbox" checked={openOnly} onChange={(e) => setOpenOnly(e.target.checked)} className="h-4 w-4 rounded border-slate-300" />
          Open tickets only
        </label>
      </div>

      {breakdowns.loading && !breakdowns.data && <Spinner label="Loading breakdowns" />}
      <ErrorAlert error={breakdowns.error} onRetry={breakdowns.reload} />
      {breakdowns.data && (
        <div className="mt-3 grid gap-6 lg:grid-cols-2">
          <Card title="By priority">
            <BreakdownTable rows={breakdowns.data[0].map((p) => ({ label: PRIORITY_LABEL[p.priority], count: p.count }))} />
          </Card>
          <Card title="By category">
            <BreakdownTable rows={breakdowns.data[1].map((c) => ({ label: c.categoryName, sub: KIND_LABEL[c.kind], count: c.count }))} />
          </Card>
        </div>
      )}
    </>
  )
}

/** A table with a thin proportion bar per row: readable numbers plus a quick visual. */
function BreakdownTable({ rows }: { rows: { label: string; sub?: string; count: number }[] }) {
  const total = rows.reduce((sum, r) => sum + r.count, 0)
  return (
    <table className="min-w-full text-sm">
      <thead className="text-left text-xs uppercase tracking-wide text-navy-500">
        <tr><th scope="col" className="pb-2">Group</th><th scope="col" className="pb-2 text-right">Tickets</th><th scope="col" className="w-1/3 pb-2 pl-4">Share</th></tr>
      </thead>
      <tbody className="divide-y divide-slate-100">
        {rows.map((r) => {
          const pct = total ? Math.round((r.count / total) * 100) : 0
          return (
            <tr key={r.label}>
              <td className="py-2">
                <span className="text-navy-900">{r.label}</span>
                {r.sub && r.sub.toLowerCase() !== r.label.toLowerCase() && <span className="ml-2 text-xs text-navy-500">{r.sub}</span>}
              </td>
              <td className="py-2 text-right tabular-nums text-navy-900">{r.count}</td>
              <td className="py-2 pl-4">
                <div className="flex items-center gap-2">
                  <div className="h-1.5 flex-1 rounded-full bg-slate-100">
                    <div className="h-1.5 rounded-full bg-[#257de0]" style={{ width: `${pct}%` }} />
                  </div>
                  <span className="w-9 text-right text-xs tabular-nums text-navy-600">{pct}%</span>
                </div>
              </td>
            </tr>
          )
        })}
      </tbody>
    </table>
  )
}
