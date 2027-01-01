import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import { categoryApi, incidentApi } from '../api/endpoints'
import { Button } from '../components/Button'
import { Card, PageHeader } from '../components/Card'
import { ErrorAlert, Spinner } from '../components/Feedback'
import { RadioCards, Select, TextArea, TextInput } from '../components/Form'
import { SCOPE_LABEL, SEVERITY_HELP, SEVERITY_LABEL } from '../lib/format'
import { useAsync } from '../lib/useAsync'
import type { ImpactScope, Severity } from '../types/api'

const SEVERITIES: Severity[] = ['MINOR', 'MAJOR', 'BLOCKING']
const SCOPES: ImpactScope[] = ['JUST_ME', 'MY_TEAM', 'MULTIPLE_TEAMS', 'WHOLE_COMPANY']

export function SubmitTicketPage() {
  const navigate = useNavigate()
  const categories = useAsync(() => categoryApi.listActive(), [])
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [severity, setSeverity] = useState<Severity | ''>('')
  const [scope, setScope] = useState<ImpactScope | ''>('')
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  const fieldError = (field: string) => (error instanceof ApiError ? error.fieldMessage(field) : undefined)
  const complete = title.trim().length >= 5 && description.trim().length >= 10 && categoryId && severity && scope
  const selectedCategory = categories.data?.find((c) => String(c.id) === categoryId)

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    if (!severity || !scope) return
    setBusy(true)
    setError(null)
    try {
      const created = await incidentApi.create({
        title,
        description,
        categoryId: Number(categoryId),
        severity,
        impactScope: scope,
      })
      navigate(`/tickets/${created.id}`, { state: { justCreated: true } })
    } catch (err) {
      setError(err)
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Report an issue" description="Tell us what's wrong. We'll set the priority automatically from your answers." />
      <Card className="max-w-3xl">
        {categories.loading && <Spinner label="Loading categories" />}
        {categories.error != null && <ErrorAlert error={categories.error} onRetry={categories.reload} />}
        {categories.data && (
          <form onSubmit={handleSubmit} className="space-y-6" noValidate>
            {error != null && <ErrorAlert error={error} />}
            <TextInput
              label="Short summary"
              placeholder="e.g. VPN disconnects every few minutes"
              maxLength={120}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              hint="5–120 characters"
              error={fieldError('title')}
            />
            <TextArea
              label="What's happening?"
              rows={5}
              maxLength={5000}
              placeholder="What were you doing, what did you expect, and what happened instead? Include any error messages."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              hint="At least 10 characters"
              error={fieldError('description')}
            />
            <Select
              label="Category"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              hint={selectedCategory?.description}
              error={fieldError('categoryId')}
            >
              <option value="">Choose a category…</option>
              {categories.data.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </Select>
            <RadioCards
              legend="How much is this stopping you from working?"
              name="severity"
              value={severity}
              onChange={setSeverity}
              options={SEVERITIES.map((s) => ({ value: s, title: SEVERITY_LABEL[s], description: SEVERITY_HELP[s] }))}
            />
            <RadioCards
              legend="Who is affected?"
              name="scope"
              value={scope}
              onChange={setScope}
              options={SCOPES.map((s) => ({ value: s, title: SCOPE_LABEL[s] }))}
            />
            <div className="flex justify-end gap-3 border-t border-slate-100 pt-5">
              <Button type="button" variant="secondary" onClick={() => navigate(-1)}>
                Cancel
              </Button>
              <Button type="submit" busy={busy} disabled={!complete}>
                Submit ticket
              </Button>
            </div>
          </form>
        )}
      </Card>
    </>
  )
}
