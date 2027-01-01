import { useState } from 'react'
import { Link } from 'react-router-dom'
import { incidentApi, type IncidentQuery } from '../api/endpoints'
import { Card, PageHeader } from '../components/Card'
import { EmptyState, ErrorAlert, Spinner } from '../components/Feedback'
import { Pagination } from '../components/Pagination'
import { TicketFilters } from '../components/TicketFilters'
import { TicketTable } from '../components/TicketTable'
import { useAsync } from '../lib/useAsync'

export function MyTicketsPage() {
  const [query, setQuery] = useState<IncidentQuery>({ sort: 'updated', page: 0, size: 20 })
  // reportedByMe: for employees the server forces this anyway; for staff it means "tickets I raised".
  const tickets = useAsync(() => incidentApi.search({ ...query, reportedByMe: true }), [JSON.stringify(query)])
  const filtered = Boolean(query.q || query.status || query.activeOnly || query.priority || query.categoryId)

  return (
    <>
      <PageHeader
        title="My tickets"
        description="Everything you've reported and where it stands."
        actions={
          <Link to="/tickets/new" className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700">
            Report an issue
          </Link>
        }
      />
      <Card>
        <TicketFilters value={query} onChange={setQuery} />
        <div className="mt-4">
          {tickets.loading && !tickets.data && <Spinner label="Loading tickets" />}
          <ErrorAlert error={tickets.error} onRetry={tickets.reload} />
          {tickets.data && tickets.data.content.length === 0 && (
            <EmptyState
              title={filtered ? 'No tickets match these filters' : "You haven't reported any issues yet"}
              description={filtered ? 'Try clearing a filter.' : 'When something stops working, report it here and track the fix.'}
            />
          )}
          {tickets.data && tickets.data.content.length > 0 && (
            <>
              <TicketTable tickets={tickets.data.content} showAssignee />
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
