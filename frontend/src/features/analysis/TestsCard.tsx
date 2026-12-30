import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import { short } from '../github/graphModel'

type Suggestion = { method: string; strength: string; reason: string }

export default function TestsCard({ id }: { id: string }) {
  const [tests, setTests] = useState<Suggestion[] | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Suggestion[]>(`/api/analysis/${id}/tests`)
      .then((res) => setTests(res.data))
      .catch(() => setError('Could not load test recommendations.'))
  }, [id])

  return (
    <section className="mt-4 rounded-md border border-slate-800 bg-slate-900 p-4">
      <h2 className="font-semibold text-cyan-400">Recommended tests{tests ? ` (${tests.length})` : ''}</h2>
      {error && <p role="alert" className="text-red-400">{error}</p>}
      {!tests && !error && <p className="text-slate-400">Loading...</p>}
      {tests?.length === 0 && (
        <p className="text-sm text-slate-400">
          No related tests were found. This does not mean the change is safe.
        </p>
      )}
      <ul className="mt-2 space-y-2 text-sm">
        {tests?.map((t) => (
          <li key={t.method} className="break-all">
            <span className="mr-2 text-xs text-orange-400">{t.strength}</span>
            <span className="text-blue-400" title={t.method}>{short(t.method)}</span>
            <p className="text-slate-400">{t.reason.replace(/[\w.]+#/g, '')}</p>
          </li>
        ))}
      </ul>
      {tests && tests.length > 0 && (
        <p className="mt-3 text-xs text-slate-400">CodeScope has not run these tests. SIMILAR suggestions need the AI service to be running.</p>
      )}
    </section>
  )
}
