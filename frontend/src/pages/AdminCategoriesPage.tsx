import { useState, type FormEvent } from 'react'
import { categoryApi } from '../api/endpoints'
import { Button } from '../components/Button'
import { Card, PageHeader } from '../components/Card'
import { ErrorAlert, Spinner } from '../components/Feedback'
import { FilterSelect, Select, TextInput } from '../components/Form'
import { KIND_LABEL } from '../lib/format'
import { useAsync } from '../lib/useAsync'
import type { Category, CategoryKind } from '../types/api'

const KINDS = Object.keys(KIND_LABEL) as CategoryKind[]

export function AdminCategoriesPage() {
  const categories = useAsync(() => categoryApi.listAll(), [])
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [kind, setKind] = useState<CategoryKind>('OTHER')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [editing, setEditing] = useState<{ id: number; name: string } | null>(null)

  const replace = (updated: Category) =>
    categories.setData((categories.data ?? []).map((c) => (c.id === updated.id ? updated : c)))

  const create = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await categoryApi.create(name, description, kind)
      categories.setData([...(categories.data ?? []), created].sort((a, b) => a.name.localeCompare(b.name)))
      setName('')
      setDescription('')
      setKind('OTHER')
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  const update = async (id: number, changes: Partial<Pick<Category, 'name' | 'kind' | 'active'>>) => {
    setError(null)
    try {
      replace(await categoryApi.update(id, changes))
      setEditing(null)
    } catch (err) {
      setError(err)
    }
  }

  return (
    <>
      <PageHeader
        title="Categories"
        description="The options employees pick from. The “kind” tells the priority rules how to treat a category."
      />
      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="All categories" className="lg:col-span-2">
          <ErrorAlert error={error} />
          {categories.loading && !categories.data && <Spinner label="Loading categories" />}
          <ErrorAlert error={categories.error} onRetry={categories.reload} />
          {categories.data && (
            <ul className="divide-y divide-slate-100">
              {categories.data.map((c) => (
                <li key={c.id} className="flex flex-wrap items-center gap-3 py-3">
                  <div className="min-w-0 flex-1">
                    {editing?.id === c.id ? (
                      <form
                        className="flex gap-2"
                        onSubmit={(e) => {
                          e.preventDefault()
                          update(c.id, { name: editing.name })
                        }}
                      >
                        <label className="flex-1">
                          <span className="sr-only">New name for {c.name}</span>
                          <input className="w-full rounded-lg border border-slate-300 px-2 py-1 text-sm" value={editing.name} onChange={(e) => setEditing({ id: c.id, name: e.target.value })} autoFocus />
                        </label>
                        <Button size="sm" type="submit" disabled={!editing.name.trim()}>Save</Button>
                        <Button size="sm" variant="ghost" type="button" onClick={() => setEditing(null)}>Cancel</Button>
                      </form>
                    ) : (
                      <>
                        <p className={`font-medium ${c.active ? 'text-navy-900' : 'text-slate-400 line-through'}`}>{c.name}</p>
                        {c.description && <p className="text-xs text-navy-500">{c.description}</p>}
                      </>
                    )}
                  </div>
                  <div className="w-40">
                    <FilterSelect label={`Kind for ${c.name}`} value={c.kind} onChange={(e) => update(c.id, { kind: e.target.value as CategoryKind })}>
                      {KINDS.map((k) => <option key={k} value={k}>{KIND_LABEL[k]}</option>)}
                    </FilterSelect>
                  </div>
                  {editing?.id !== c.id && (
                    <Button size="sm" variant="ghost" onClick={() => setEditing({ id: c.id, name: c.name })}>Rename</Button>
                  )}
                  <Button size="sm" variant={c.active ? 'danger' : 'secondary'} onClick={() => update(c.id, { active: !c.active })}>
                    {c.active ? 'Deactivate' : 'Reactivate'}
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card title="Add a category">
          <form onSubmit={create} className="space-y-4">
            <TextInput label="Name" value={name} maxLength={50} onChange={(e) => setName(e.target.value)} />
            <TextInput label="Description (optional)" value={description} maxLength={255} onChange={(e) => setDescription(e.target.value)} />
            <Select label="Kind" value={kind} onChange={(e) => setKind(e.target.value as CategoryKind)} hint="e.g. a “Printers” category is kind Hardware">
              {KINDS.map((k) => <option key={k} value={k}>{KIND_LABEL[k]}</option>)}
            </Select>
            <Button type="submit" busy={busy} disabled={!name.trim()} className="w-full">Add category</Button>
          </form>
          <p className="mt-4 text-xs text-navy-500">Categories are never deleted, because old tickets still refer to them. Deactivate one to hide it from the form.</p>
        </Card>
      </div>
    </>
  )
}
