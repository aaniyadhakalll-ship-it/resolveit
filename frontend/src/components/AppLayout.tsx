// The frame around every signed-in page: sidebar navigation (which links you see depends on
// your role), plus a top bar with your name and a logout button. On phones the sidebar
// collapses behind a menu button.

import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { RoleBadge } from './Badges'
import type { Role } from '../types/api'

interface NavItem {
  to: string
  label: string
  roles: Role[]
}

const NAV: NavItem[] = [
  { to: '/admin', label: 'Admin dashboard', roles: ['ADMIN'] },
  { to: '/agent', label: 'Agent queue', roles: ['AGENT', 'ADMIN'] },
  { to: '/tickets/new', label: 'Report an issue', roles: ['EMPLOYEE', 'AGENT', 'ADMIN'] },
  { to: '/my-tickets', label: 'My tickets', roles: ['EMPLOYEE', 'AGENT', 'ADMIN'] },
  { to: '/admin/reports', label: 'Reports', roles: ['ADMIN'] },
  { to: '/admin/users', label: 'Users', roles: ['ADMIN'] },
  { to: '/admin/categories', label: 'Categories', roles: ['ADMIN'] },
]

export function AppLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  if (!user) return null

  const items = NAV.filter((item) => item.roles.includes(user.role))

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  const links = (
    <nav aria-label="Main" className="space-y-1">
      {items.map((item) => (
        <NavLink
          key={item.to}
          to={item.to}
          end
          onClick={() => setMenuOpen(false)}
          className={({ isActive }) =>
            `block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
              isActive ? 'bg-blue-600 text-white' : 'text-slate-300 hover:bg-navy-800 hover:text-white'
            }`
          }
        >
          {item.label}
        </NavLink>
      ))}
    </nav>
  )

  return (
    <div className="min-h-screen lg:flex">
      {/* Sidebar (desktop) */}
      <aside className="hidden w-60 shrink-0 flex-col bg-navy-900 px-4 py-6 lg:flex">
        <Brand />
        <div className="mt-8 flex-1">{links}</div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between gap-4 border-b border-slate-200 bg-white px-4 py-3 sm:px-6">
          <div className="flex items-center gap-3 lg:hidden">
            <button
              type="button"
              onClick={() => setMenuOpen((o) => !o)}
              aria-expanded={menuOpen}
              aria-controls="mobile-nav"
              className="rounded-lg p-2 text-navy-700 hover:bg-slate-100"
            >
              <span className="sr-only">Toggle menu</span>
              <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M3 5h14M3 10h14M3 15h14" strokeLinecap="round" />
              </svg>
            </button>
            <span className="font-semibold text-navy-900">ResolveIT</span>
          </div>
          <div className="ml-auto flex items-center gap-3">
            <div className="hidden text-right sm:block">
              <p className="text-sm font-medium text-navy-900">{user.fullName}</p>
              <p className="text-xs text-navy-500">{user.email}</p>
            </div>
            <RoleBadge role={user.role} />
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg px-3 py-1.5 text-sm font-medium text-navy-700 ring-1 ring-slate-300 hover:bg-slate-50"
            >
              Log out
            </button>
          </div>
        </header>

        {menuOpen && (
          <div id="mobile-nav" className="bg-navy-900 px-4 py-4 lg:hidden">
            {links}
          </div>
        )}

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export function Brand({ dark = true }: { dark?: boolean }) {
  return (
    <div className="flex items-center gap-2">
      <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-600" aria-hidden>
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="white" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
          <path d="M5 13l4 4L19 7" />
        </svg>
      </span>
      <span className={`text-lg font-semibold tracking-tight ${dark ? 'text-white' : 'text-navy-900'}`}>ResolveIT</span>
    </div>
  )
}
