import axios from 'axios'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'

export default function ForgotPasswordPage() {
  const [value, setValue] = useState('')
  const [busy, setBusy] = useState(false)
  const [done, setDone] = useState(false)
  const [error, setError] = useState('')

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await axios.post('/api/auth/forgot-password', { email: value })
      setDone(true)
    } catch (e) {
      setError((axios.isAxiosError(e) && e.response?.data?.detail) || 'Could not send the request.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      <form onSubmit={submit}
        className="w-full max-w-md space-y-4 rounded-xl border border-slate-800 bg-slate-900 p-8">
        <h1 className="text-2xl font-semibold text-cyan-400">Send reset link</h1>
        {done ? <p role="status">If that email has an account, a reset link has been sent.</p> : (
          <>
            <label className="block text-sm">
              Email
              <input type="email" required value={value}
                onChange={(e) => setValue(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-700 bg-slate-950 px-3 py-2" />
            </label>
            {error && <p role="alert" className="text-sm text-red-400">{error}</p>}
            <button disabled={busy}
              className="w-full rounded-md bg-cyan-500 py-2 font-semibold text-slate-950 disabled:opacity-50">
              {busy ? 'Please wait...' : 'Send reset link'}
            </button>
          </>
        )}
        <Link className="block text-sm text-blue-400" to="/login">Back to sign in</Link>
      </form>
    </main>
  )
}
