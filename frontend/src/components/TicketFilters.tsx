import { useEffect, useState } from 'react'
import type { IncidentQuery } from '../api/endpoints'
import { categoryApi } from '../api/endpoints'
import { useAsync } from '../lib/useAsync'
import { PRIORITIES, PRIORITY_LABEL, STATUSES, STATUS_LABEL } from '../lib/format'
import { FilterSelect } from './Form'
import type { IncidentStatus, Priority } from '../types/api'

/** Search box + dropdown filters. Changes are reported up; the parent re-runs the search. */
export function TicketFilters({ value, onChange }: { value: IncidentQuery; onChange: (q: IncidentQuery) => void }) {
  const categories = useAsync(() => categoryApi.listActive(), [])
  const [text, setText] = useState(value.q ?? '')

  // Wait until typing pauses for 300 ms before searching, so we don't send a request per key.
  useEffect(() => {
    const timer = setTimeout(() => {
      if ((value.q ?? '') !== text) onChange({ ...value, q: text || undefined, page: 0 })
    }, 300)
    return () => clearTimeout(timer)
  }, [text]) // eslint-disable-line react-hooks/exhaustive-deps

  const statusValue = value.status ?? (value.activeOnly ? 'ACTIVE' : '')

  return (
    <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-5">
      <label className="block lg:col-span-2">
        <span className="sr-only">Search tickets</span>
        <input
          type="search"
          placeholder="Search title or description…"
          value={text}
          onChange={(e) => setText(e.target.value)}
          className="block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm shadow-sm focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/30"
        />
      </label>
      <FilterSelect
        label="Status"
        value={statusValue}
        onChange={(e) => {
          const v = e.target.value
          onChange({
            ...value,
            status: v && v !== 'ACTIVE' ? (v as IncidentStatus) : undefined,
            activeOnly: v === 'ACTIVE' ? true : undefined,
            page: 0,
          })
        }}
      >
        <option value="">All statuses</option>
        <option value="ACTIVE">Needs work</option>
        {STATUSES.map((s) => (
          <option key={s} value={s}>{STATUS_LABEL[s]}</option>
        ))}
      </FilterSelect>
      <FilterSelect
        label="Priority"
        value={value.priority ?? ''}
        onChange={(e) => onChange({ ...value, priority: (e.target.value || undefined) as Priority | undefined, page: 0 })}
      >
        <option value="">All priorities</option>
        {PRIORITIES.map((p) => (
          <option key={p} value={p}>{PRIORITY_LABEL[p]}</option>
        ))}
      </FilterSelect>
      <FilterSelect
        label="Category"
        value={value.categoryId ?? ''}
        onChange={(e) => onChange({ ...value, categoryId: e.target.value ? Number(e.target.value) : undefined, page: 0 })}
      >
        <option value="">All categories</option>
        {categories.data?.map((c) => (
          <option key={c.id} value={c.id}>{c.name}</option>
        ))}
      </FilterSelect>
    </div>
  )
}
