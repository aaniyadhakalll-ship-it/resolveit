// Labelled form controls. Every input has a visible <label>, and errors are linked to the
// input with aria-describedby so screen readers announce them.

import { useId, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes } from 'react'

const control =
  'block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-navy-900 shadow-sm placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/30 disabled:bg-slate-50 aria-[invalid=true]:border-red-400'

interface FieldProps {
  label: string
  hint?: string
  error?: string
  children: (props: { id: string; describedBy?: string; invalid: boolean }) => ReactNode
}

export function Field({ label, hint, error, children }: FieldProps) {
  const id = useId()
  const hintId = hint ? `${id}-hint` : undefined
  const errorId = error ? `${id}-error` : undefined
  const describedBy = [hintId, errorId].filter(Boolean).join(' ') || undefined
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-navy-800">
        {label}
      </label>
      {children({ id, describedBy, invalid: Boolean(error) })}
      {hint && !error && (
        <p id={hintId} className="mt-1 text-xs text-navy-500">
          {hint}
        </p>
      )}
      {error && (
        <p id={errorId} className="mt-1 text-xs font-medium text-red-700">
          {error}
        </p>
      )}
    </div>
  )
}

type WithField = { label: string; hint?: string; error?: string }

export function TextInput({ label, hint, error, ...rest }: WithField & InputHTMLAttributes<HTMLInputElement>) {
  return (
    <Field label={label} hint={hint} error={error}>
      {({ id, describedBy, invalid }) => (
        <input id={id} aria-describedby={describedBy} aria-invalid={invalid} className={control} {...rest} />
      )}
    </Field>
  )
}

export function TextArea({ label, hint, error, ...rest }: WithField & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <Field label={label} hint={hint} error={error}>
      {({ id, describedBy, invalid }) => (
        <textarea id={id} aria-describedby={describedBy} aria-invalid={invalid} className={control} {...rest} />
      )}
    </Field>
  )
}

export function Select({ label, hint, error, children, ...rest }: WithField & SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <Field label={label} hint={hint} error={error}>
      {({ id, describedBy, invalid }) => (
        <select id={id} aria-describedby={describedBy} aria-invalid={invalid} className={control} {...rest}>
          {children}
        </select>
      )}
    </Field>
  )
}

/** A compact select without a visible label (label is still there for screen readers). */
export function FilterSelect({ label, children, ...rest }: { label: string } & SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <label className="block">
      <span className="sr-only">{label}</span>
      <select className={`${control} py-1.5`} {...rest}>
        {children}
      </select>
    </label>
  )
}

/** Big clickable radio options with a title and a plain-language explanation. */
export function RadioCards<T extends string>({ legend, name, value, options, onChange }: {
  legend: string
  name: string
  value: T | ''
  options: { value: T; title: string; description?: string }[]
  onChange: (value: T) => void
}) {
  return (
    <fieldset>
      <legend className="mb-2 block text-sm font-medium text-navy-800">{legend}</legend>
      <div className={`grid gap-2 sm:grid-cols-2 ${options.length === 3 ? 'lg:grid-cols-3' : 'lg:grid-cols-4'}`}>
        {options.map((o) => (
          <label
            key={o.value}
            className={`cursor-pointer rounded-lg border p-3 text-sm transition-colors has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-blue-500 ${
              value === o.value ? 'border-blue-600 bg-blue-50 ring-1 ring-blue-600' : 'border-slate-300 bg-white hover:border-slate-400'
            }`}
          >
            <input
              type="radio"
              name={name}
              value={o.value}
              checked={value === o.value}
              onChange={() => onChange(o.value)}
              className="sr-only"
            />
            <span className="block font-medium text-navy-900">{o.title}</span>
            {o.description && <span className="mt-0.5 block text-xs text-navy-600">{o.description}</span>}
          </label>
        ))}
      </div>
    </fieldset>
  )
}
