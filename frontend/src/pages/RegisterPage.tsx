import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import { homePathFor, useAuth } from '../auth/AuthContext'
import { Button } from '../components/Button'
import { ErrorAlert } from '../components/Feedback'
import { TextInput } from '../components/Form'
import { AuthLayout } from './AuthLayout'

export function RegisterPage() {
  const { user, register } = useAuth()
  const navigate = useNavigate()
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to={homePathFor(user.role)} replace />

  const fieldError = (field: string) => (error instanceof ApiError ? error.fieldMessage(field) : undefined)

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await register(fullName, email, password)
      navigate(homePathFor(created.role), { replace: true })
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthLayout title="Create your account" subtitle="New accounts are employee accounts. IT can upgrade your access later.">
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {error instanceof ApiError && error.fieldErrors.length === 0 && <ErrorAlert error={error} />}
        {!(error instanceof ApiError) && <ErrorAlert error={error} />}
        <TextInput label="Full name" autoComplete="name" required value={fullName} onChange={(e) => setFullName(e.target.value)} error={fieldError('fullName')} />
        <TextInput label="Work email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} error={fieldError('email')} />
        <TextInput
          label="Password"
          type="password"
          autoComplete="new-password"
          required
          hint="At least 8 characters, with a letter and a number."
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={fieldError('password')}
        />
        <Button type="submit" className="w-full" busy={busy} disabled={!fullName || !email || !password}>
          Create account
        </Button>
      </form>
      <p className="mt-6 text-center text-sm text-navy-600">
        Already have an account?{' '}
        <Link to="/login" className="font-medium text-blue-700 hover:underline">
          Sign in
        </Link>
      </p>
    </AuthLayout>
  )
}
