// The one place that talks HTTP. Every API call goes through `api()`, which:
//  * adds the login token to the Authorization header
//  * turns JSON responses into JavaScript objects
//  * turns error responses into an ApiError with the server's message
//  * logs the user out if the server says their token is no longer valid (401)

import type { FieldError } from '../types/api'

const API_BASE = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? ''
const TOKEN_KEY = 'resolveit.token'

// The token lives in memory, with a copy in sessionStorage so a page refresh doesn't log you
// out. sessionStorage is cleared when the tab closes (safer than localStorage, which persists).
let token: string | null = sessionStorage.getItem(TOKEN_KEY)
let onUnauthorized: (() => void) | null = null

export function getToken(): string | null {
  return token
}

export function setToken(value: string | null): void {
  token = value
  if (value) sessionStorage.setItem(TOKEN_KEY, value)
  else sessionStorage.removeItem(TOKEN_KEY)
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  onUnauthorized = handler
}

export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: FieldError[]

  constructor(message: string, status: number, fieldErrors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }

  /** The validation message for one field, if the server reported one. */
  fieldMessage(field: string): string | undefined {
    return this.fieldErrors.find((e) => e.field === field)?.message
  }
}

type QueryValue = string | number | boolean | null | undefined

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  query?: Record<string, QueryValue>
}

function buildUrl(path: string, query?: Record<string, QueryValue>): string {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value))
  }
  const qs = params.toString()
  return `${API_BASE}${path}${qs ? `?${qs}` : ''}`
}

export async function api<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response: Response
  try {
    response = await fetch(buildUrl(path, options.query), {
      method: options.method ?? 'GET',
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    })
  } catch {
    throw new ApiError('Cannot reach the server. Check that the backend is running.', 0)
  }

  const text = await response.text()
  const data = text ? safeJson(text) : null

  if (!response.ok) {
    if (response.status === 401 && token) onUnauthorized?.()
    const serverMessage =
      data && typeof data === 'object' && 'message' in data ? String(data.message) : ''
    const message: string = serverMessage || response.statusText || 'Request failed'
    const fieldErrors =
      data && typeof data === 'object' && 'fieldErrors' in data && Array.isArray(data.fieldErrors)
        ? (data.fieldErrors as FieldError[])
        : []
    throw new ApiError(message, response.status, fieldErrors)
  }
  return data as T
}

function safeJson(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

/** Human-readable message for any thrown error. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.fieldErrors.length > 0) {
      return `${error.message}: ${error.fieldErrors.map((f) => `${f.field} ${f.message}`).join(', ')}`
    }
    return error.message
  }
  return error instanceof Error ? error.message : 'Something went wrong'
}
