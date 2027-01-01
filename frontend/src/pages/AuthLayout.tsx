import type { ReactNode } from 'react'
import { Brand } from '../components/AppLayout'

/** Two-column layout for login and registration: a short pitch on the left, the form on the right. */
export function AuthLayout({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <div className="hidden flex-col justify-between bg-navy-900 p-12 text-white lg:flex">
        <Brand />
        <div>
          <h2 className="max-w-md text-3xl font-semibold leading-tight">
            Report IT issues in a minute. Track every fix from open to closed.
          </h2>
          <ul className="mt-6 space-y-2 text-sm text-slate-300">
            <li>Automatic priority so urgent problems get seen first</li>
            <li>Clear status updates at every step</li>
            <li>A complete, tamper-proof history for every ticket</li>
          </ul>
        </div>
        <p className="text-xs text-slate-400">ResolveIT · Internal IT service management</p>
      </div>
      <div className="flex items-center justify-center px-4 py-12 sm:px-8">
        <div className="w-full max-w-sm">
          <div className="mb-8 lg:hidden">
            <Brand dark={false} />
          </div>
          <h1 className="text-2xl font-semibold tracking-tight text-navy-900">{title}</h1>
          <p className="mt-1 text-sm text-navy-600">{subtitle}</p>
          <div className="mt-8">{children}</div>
        </div>
      </div>
    </div>
  )
}
