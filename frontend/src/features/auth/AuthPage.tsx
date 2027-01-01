import { zodResolver } from '@hookform/resolvers/zod'
import axios from 'axios'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, Navigate } from 'react-router'
import { z } from 'zod'
import { useAuth } from './AuthContext'
import GoogleButton from './GoogleButton'

const loginSchema = z.object({
  email: z.email('Enter a valid email'),
  password: z.string().min(1, 'Enter your password').max(72),
  displayName: z.string(),
})

const registerSchema = loginSchema.extend({
  password: z.string().min(8, 'Use at least 8 characters').max(72),
  displayName: z.string().trim().min(1, 'Enter your name').max(100),
})

type Fields = z.infer<typeof loginSchema>

const labels = { displayName: 'Name', email: 'Email', password: 'Password' }

export default function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const isRegister = mode === 'register'
  const { user, login, loginWithGoogle } = useAuth()
  const [error, setError] = useState('')
  const { register, handleSubmit, formState } = useForm<Fields>({
    resolver: zodResolver(isRegister ? registerSchema : loginSchema),
    defaultValues: { email: '', password: '', displayName: '' },
  })

  if (user) return <Navigate to="/" replace />

  async function submit(values: Fields) {
    setError('')
    try {
      if (isRegister) await axios.post('/api/auth/register', values)
      await login(values.email, values.password)
    } catch (e) {
      setError((axios.isAxiosError(e) && e.response?.data?.detail) || 'Could not reach the server.')
    }
  }

  async function google(credential: string) {
    setError('')
    try {
      await loginWithGoogle(credential)
    } catch (e) {
      setError((axios.isAxiosError(e) && e.response?.data?.detail) || 'Could not reach the server.')
    }
  }

  const names = isRegister
    ? (['displayName', 'email', 'password'] as const)
    : (['email', 'password'] as const)

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      <form noValidate onSubmit={handleSubmit(submit)}
        className="w-full max-w-md space-y-4 rounded-xl border border-slate-800 bg-slate-900 p-8">
        <h1 className="text-2xl font-semibold text-cyan-400">
          {isRegister ? 'Create your account' : 'Sign in to CodeScope'}
        </h1>
        {names.map((name) => (
          <label key={name} className="block text-sm">
            {labels[name]}
            <input {...register(name)}
              type={name === 'password' ? 'password' : name === 'email' ? 'email' : 'text'}
              className="mt-1 w-full rounded-md border border-slate-700 bg-slate-950 px-3 py-2 focus:border-cyan-400 focus:outline-none" />
            <span className="text-red-400">{formState.errors[name]?.message}</span>
          </label>
        ))}
        {error && <p role="alert" className="text-sm text-red-400">{error}</p>}
        <button disabled={formState.isSubmitting}
          className="w-full rounded-md bg-cyan-500 py-2 font-semibold text-slate-950 disabled:opacity-50">
          {isRegister ? 'Register' : 'Sign in'}
        </button>
        <GoogleButton onCredential={google} />
        {!isRegister && (
          <Link className="block text-sm text-blue-400" to="/forgot-password">Forgot password?</Link>
        )}
        <Link className="block text-sm text-blue-400" to={isRegister ? '/login' : '/register'}>
          {isRegister ? 'I already have an account' : 'Create an account'}
        </Link>
      </form>
    </main>
  )
}
