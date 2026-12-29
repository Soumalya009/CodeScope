import { zodResolver } from '@hookform/resolvers/zod'
import axios from 'axios'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { api } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'

const nameSchema = z.object({ displayName: z.string().trim().min(1, 'Enter your name').max(100) })

const passwordSchema = z.object({
  currentPassword: z.string().min(1, 'Enter your current password').max(72),
  newPassword: z.string().min(8, 'Use at least 8 characters').max(72),
  confirm: z.string(),
}).refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })

const box = 'max-w-md space-y-3 rounded-xl border border-slate-800 bg-slate-900 p-4'
const input = 'mt-1 w-full rounded-md border border-slate-700 bg-slate-950 px-3 py-2'
const button = 'rounded-md bg-cyan-500 px-4 py-2 font-semibold text-slate-950 disabled:opacity-50'

function message(e: unknown) {
  return (axios.isAxiosError(e) && e.response?.data?.detail) || 'Could not save.'
}

export default function ProfilePage() {
  const { user, logout } = useAuth()
  const [error, setError] = useState('')
  const name = useForm({
    resolver: zodResolver(nameSchema),
    defaultValues: { displayName: user?.displayName ?? '' },
  })
  const password = useForm({
    resolver: zodResolver(passwordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirm: '' },
  })

  async function saveName(values: z.infer<typeof nameSchema>) {
    setError('')
    try {
      await api.put('/api/users/me', values)
      window.location.reload()
    } catch (e) {
      setError(message(e))
    }
  }

  async function savePassword({ currentPassword, newPassword }: z.infer<typeof passwordSchema>) {
    setError('')
    try {
      await api.put('/api/users/me/password', { currentPassword, newPassword })
      await logout()
    } catch (e) {
      setError(message(e))
    }
  }

  const fields = [
    ['currentPassword', 'Current password'],
    ['newPassword', 'New password'],
    ['confirm', 'Repeat new password'],
  ] as const

  return (
    <main className="space-y-4 p-6">
      <h1 className="text-2xl font-semibold text-cyan-400">Profile</h1>
      <p className="text-slate-400">{user?.email} ({user?.role})</p>
      {error && <p role="alert" className="text-red-400">{error}</p>}

      <form noValidate onSubmit={name.handleSubmit(saveName)} className={box}>
        <label className="block text-sm">Name<input {...name.register('displayName')} className={input} /></label>
        <p className="text-sm text-red-400">{name.formState.errors.displayName?.message}</p>
        <button disabled={name.formState.isSubmitting} className={button}>Save name</button>
      </form>

      <form noValidate onSubmit={password.handleSubmit(savePassword)} className={box}>
        {fields.map(([field, label]) => (
          <label key={field} className="block text-sm">
            {label}
            <input type="password" {...password.register(field)} className={input} />
            <span className="text-red-400">{password.formState.errors[field]?.message}</span>
          </label>
        ))}
        <p className="text-xs text-slate-400">You will need to sign in again afterwards.</p>
        <button disabled={password.formState.isSubmitting} className={button}>Change password</button>
      </form>
    </main>
  )
}
