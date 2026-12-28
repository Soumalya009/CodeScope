import axios from 'axios'
import { useEffect, useState } from 'react'

export default function HomePage() {
  const [status, setStatus] = useState('Checking...')

  useEffect(() => {
    axios
      .get<{ status: string }>('/actuator/health', { timeout: 5000 })
      .then((res) => setStatus(res.data.status === 'UP' ? 'Connected' : 'Unavailable'))
      .catch(() => setStatus('Unavailable'))
  }, [])

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      <section className="w-full max-w-md rounded-xl border border-slate-800 bg-slate-900 p-8 shadow-lg">
        <h1 className="text-3xl font-semibold text-cyan-400">CodeScope</h1>
        <p className="mt-2 text-slate-400">See the Impact Behind Every Code Change.</p>
        <p className="mt-6 text-sm">
          Backend: <span className="font-medium text-blue-400">{status}</span>
        </p>
      </section>
    </main>
  )
}
