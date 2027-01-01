import { useEffect, useState } from 'react'
import { adminUserApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { RoleBadge } from '../components/Badges'
import { Button } from '../components/Button'
import { Card, PageHeader } from '../components/Card'
import { EmptyState, ErrorAlert, Spinner } from '../components/Feedback'
import { FilterSelect } from '../components/Form'
import { Pagination } from '../components/Pagination'
import { formatDateTime, ROLE_LABEL } from '../lib/format'
import { useAsync } from '../lib/useAsync'
import type { Role, UserResponse } from '../types/api'

const ROLES: Role[] = ['EMPLOYEE', 'AGENT', 'ADMIN']

export function AdminUsersPage() {
  const { user: me } = useAuth()
  const [role, setRole] = useState<Role | ''>('')
  const [search, setSearch] = useState('')
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [rowError, setRowError] = useState<unknown>(null)
  const [busyId, setBusyId] = useState<number | null>(null)

  useEffect(() => {
    const t = setTimeout(() => { setQ(search); setPage(0) }, 300)
    return () => clearTimeout(t)
  }, [search])

  const users = useAsync(() => adminUserApi.list({ role: role || undefined, q: q || undefined, page, size: 20 }), [role, q, page])

  const update = async (target: UserResponse, changes: { role?: Role; active?: boolean }) => {
    setBusyId(target.id)
    setRowError(null)
    try {
      const updated = await adminUserApi.update(target.id, changes)
      if (users.data) {
        users.setData({ ...users.data, content: users.data.content.map((u) => (u.id === updated.id ? updated : u)) })
      }
    } catch (err) {
      setRowError(err)
    } finally {
      setBusyId(null)
    }
  }

  return (
    <>
      <PageHeader title="Users" description="Promote people to IT support agents or administrators, or deactivate accounts." />
      <Card>
        <div className="mb-4 grid gap-2 sm:grid-cols-3">
          <label className="block sm:col-span-2">
            <span className="sr-only">Search users</span>
            <input
              type="search"
              placeholder="Search by name or email…"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm shadow-sm"
            />
          </label>
          <FilterSelect label="Role" value={role} onChange={(e) => { setRole(e.target.value as Role | ''); setPage(0) }}>
            <option value="">All roles</option>
            {ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
          </FilterSelect>
        </div>

        <ErrorAlert error={rowError} />
        {users.loading && !users.data && <Spinner label="Loading users" />}
        <ErrorAlert error={users.error} onRetry={users.reload} />
        {users.data && users.data.content.length === 0 && <EmptyState title="No users found" />}
        {users.data && users.data.content.length > 0 && (
          <>
            <div className="overflow-x-auto">
              <table className="min-w-full text-left text-sm">
                <thead className="border-b border-slate-200 text-xs uppercase tracking-wide text-navy-500">
                  <tr>
                    <th scope="col" className="py-2 pr-4 font-medium">Name</th>
                    <th scope="col" className="py-2 pr-4 font-medium">Role</th>
                    <th scope="col" className="py-2 pr-4 font-medium">Status</th>
                    <th scope="col" className="hidden py-2 pr-4 font-medium md:table-cell">Joined</th>
                    <th scope="col" className="py-2 font-medium"><span className="sr-only">Actions</span></th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {users.data.content.map((u) => {
                    const isMe = u.id === me?.id
                    return (
                      <tr key={u.id}>
                        <td className="py-3 pr-4">
                          <div className="font-medium text-navy-900">{u.fullName}{isMe && <span className="ml-2 text-xs text-navy-500">(you)</span>}</div>
                          <div className="text-xs text-navy-500">{u.email}</div>
                        </td>
                        <td className="py-3 pr-4">
                          {isMe ? (
                            <RoleBadge role={u.role} />
                          ) : (
                            <FilterSelect
                              label={`Role for ${u.fullName}`}
                              value={u.role}
                              disabled={busyId === u.id}
                              onChange={(e) => update(u, { role: e.target.value as Role })}
                            >
                              {ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
                            </FilterSelect>
                          )}
                        </td>
                        <td className="py-3 pr-4">
                          <span className={u.active ? 'text-emerald-700' : 'text-slate-500'}>{u.active ? 'Active' : 'Deactivated'}</span>
                        </td>
                        <td className="hidden py-3 pr-4 text-navy-600 md:table-cell">{formatDateTime(u.createdAt)}</td>
                        <td className="py-3 text-right">
                          {!isMe && (
                            <Button
                              size="sm"
                              variant={u.active ? 'danger' : 'secondary'}
                              busy={busyId === u.id}
                              onClick={() => update(u, { active: !u.active })}
                            >
                              {u.active ? 'Deactivate' : 'Reactivate'}
                            </Button>
                          )}
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
            <Pagination page={users.data.page} totalPages={users.data.totalPages} totalElements={users.data.totalElements} onChange={setPage} />
          </>
        )}
      </Card>
    </>
  )
}
