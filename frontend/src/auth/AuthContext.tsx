// Keeps track of who is logged in, and makes that available to every component.
//
// React "context" is a way to share a value (here: the current user) with the whole component
// tree without passing it down through every component by hand.

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { getToken, setToken, setUnauthorizedHandler } from '../api/client'
import { authApi } from '../api/endpoints'
import type { Role, UserResponse } from '../types/api'

interface AuthState {
  user: UserResponse | null
  loading: boolean
  login: (email: string, password: string) => Promise<UserResponse>
  register: (fullName: string, email: string, password: string) => Promise<UserResponse>
  logout: () => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null)
  const [loading, setLoading] = useState<boolean>(() => getToken() !== null)

  const logout = useCallback(() => {
    setToken(null)
    setUser(null)
  }, [])

  // If the server ever answers 401 (token expired or account deactivated), log out.
  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  // On first load, if we still have a token from this tab, ask the server who we are.
  useEffect(() => {
    if (!getToken()) return
    authApi
      .me()
      .then(setUser)
      .catch(() => logout())
      .finally(() => setLoading(false))
  }, [logout])

  const login = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password)
    setToken(response.token)
    setUser(response.user)
    return response.user
  }, [])

  const register = useCallback(async (fullName: string, email: string, password: string) => {
    const response = await authApi.register(fullName, email, password)
    setToken(response.token)
    setUser(response.user)
    return response.user
  }, [])

  const value = useMemo(() => ({ user, loading, login, register, logout }), [user, loading, login, register, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}

export function isStaff(role: Role | undefined): boolean {
  return role === 'AGENT' || role === 'ADMIN'
}

/** Where each role lands after logging in. */
export function homePathFor(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin'
    case 'AGENT':
      return '/agent'
    default:
      return '/my-tickets'
  }
}
