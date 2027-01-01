// The ticket list used on "My tickets" and the agent queue.
// On small screens each ticket becomes a stacked card instead of a wide table row.

import { Link } from 'react-router-dom'
import type { IncidentSummary } from '../types/api'
import { PriorityBadge, StatusBadge } from './Badges'
import { timeAgo } from '../lib/format'

export function TicketTable({ tickets, showReporter = false, showAssignee = false }: {
  tickets: IncidentSummary[]
  showReporter?: boolean
  showAssignee?: boolean
}) {
  return (
    <>
      {/* Desktop / tablet */}
      <div className="hidden overflow-x-auto md:block">
        <table className="min-w-full text-left text-sm">
          <thead className="border-b border-slate-200 text-xs uppercase tracking-wide text-navy-500">
            <tr>
              <th scope="col" className="py-2 pr-4 font-medium">Ticket</th>
              <th scope="col" className="py-2 pr-4 font-medium">Priority</th>
              <th scope="col" className="py-2 pr-4 font-medium">Status</th>
              <th scope="col" className="py-2 pr-4 font-medium">Category</th>
              {showReporter && <th scope="col" className="py-2 pr-4 font-medium">Reporter</th>}
              {showAssignee && <th scope="col" className="py-2 pr-4 font-medium">Assignee</th>}
              <th scope="col" className="py-2 font-medium">Updated</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {tickets.map((t) => (
              <tr key={t.id} className="hover:bg-slate-50">
                <td className="max-w-md py-3 pr-4">
                  <Link to={`/tickets/${t.id}`} className="font-medium text-navy-900 hover:text-blue-700 hover:underline">
                    {t.title}
                  </Link>
                  <div className="text-xs text-navy-500">#{t.id}</div>
                </td>
                <td className="py-3 pr-4"><PriorityBadge priority={t.priority} /></td>
                <td className="py-3 pr-4"><StatusBadge status={t.status} /></td>
                <td className="py-3 pr-4 text-navy-700">{t.categoryName}</td>
                {showReporter && <td className="py-3 pr-4 text-navy-700">{t.reporter.fullName}</td>}
                {showAssignee && (
                  <td className="py-3 pr-4 text-navy-700">
                    {t.assignee?.fullName ?? <span className="text-navy-500 italic">Unassigned</span>}
                  </td>
                )}
                <td className="py-3 whitespace-nowrap text-navy-600" title={t.updatedAt}>{timeAgo(t.updatedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Mobile */}
      <ul className="space-y-3 md:hidden">
        {tickets.map((t) => (
          <li key={t.id}>
            <Link to={`/tickets/${t.id}`} className="block rounded-lg border border-slate-200 p-3 hover:border-blue-300">
              <div className="flex items-start justify-between gap-2">
                <span className="font-medium text-navy-900">{t.title}</span>
                <span className="text-xs text-navy-500">#{t.id}</span>
              </div>
              <div className="mt-2 flex flex-wrap gap-2">
                <PriorityBadge priority={t.priority} />
                <StatusBadge status={t.status} />
              </div>
              <p className="mt-2 text-xs text-navy-600">
                {t.categoryName} · updated {timeAgo(t.updatedAt)}
                {showAssignee && ` · ${t.assignee?.fullName ?? 'Unassigned'}`}
              </p>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
