// Every page and who may open it. The backend enforces the same rules; these route guards just
// stop people landing on pages that would only show "permission denied".

import { lazy, Suspense, type ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { Spinner } from './components/Feedback'
import { AppLayout } from './components/AppLayout'
import { RequireAuth } from './auth/RequireAuth'
import { homePathFor, useAuth } from './auth/AuthContext'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'
import { SubmitTicketPage } from './pages/SubmitTicketPage'
import { MyTicketsPage } from './pages/MyTicketsPage'
import { AgentDashboardPage } from './pages/AgentDashboardPage'
import { TicketDetailsPage } from './pages/TicketDetailsPage'
import { NotFoundPage } from './pages/NotFoundPage'

// Admin pages (and the charting library they use) are loaded only when an admin opens them,
// so employees download a much smaller app.
const AdminDashboardPage = lazy(() => import('./pages/AdminDashboardPage').then((m) => ({ default: m.AdminDashboardPage })))
const ReportsPage = lazy(() => import('./pages/ReportsPage').then((m) => ({ default: m.ReportsPage })))
const AdminUsersPage = lazy(() => import('./pages/AdminUsersPage').then((m) => ({ default: m.AdminUsersPage })))
const AdminCategoriesPage = lazy(() => import('./pages/AdminCategoriesPage').then((m) => ({ default: m.AdminCategoriesPage })))

function AdminOnly({ children }: { children: ReactNode }) {
  return (
    <RequireAuth roles={['ADMIN']}>
      <Suspense fallback={<Spinner label="Loading page" />}>{children}</Suspense>
    </RequireAuth>
  )
}

function Home() {
  const { user } = useAuth()
  return user ? <Navigate to={homePathFor(user.role)} replace /> : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        element={
          <RequireAuth>
            <AppLayout />
          </RequireAuth>
        }
      >
        <Route index element={<Home />} />
        <Route path="/tickets/new" element={<SubmitTicketPage />} />
        <Route path="/my-tickets" element={<MyTicketsPage />} />
        <Route path="/tickets/:id" element={<TicketDetailsPage />} />
        <Route path="/agent" element={<RequireAuth roles={['AGENT', 'ADMIN']}><AgentDashboardPage /></RequireAuth>} />
        <Route path="/admin" element={<AdminOnly><AdminDashboardPage /></AdminOnly>} />
        <Route path="/admin/reports" element={<AdminOnly><ReportsPage /></AdminOnly>} />
        <Route path="/admin/users" element={<AdminOnly><AdminUsersPage /></AdminOnly>} />
        <Route path="/admin/categories" element={<AdminOnly><AdminCategoriesPage /></AdminOnly>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
