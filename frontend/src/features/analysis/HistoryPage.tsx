import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../../lib/api'

export type Summary = {
  id: string; repository: string; baseSha: string; targetSha: string
  createdAt: string; changedCount: number; affectedCount: number
}
type Result = { content: Summary[]; page: { totalPages: number } }

export default function HistoryPage() {
  const [page, setPage] = useState(0)
  const [result, setResult] = useState<Result | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Result>('/api/analysis', { params: { page } })
      .then((res) => setResult(res.data))
      .catch(() => setError('Could not load the history.'))
  }, [page])

  return (
    <main className="max-w-3xl p-8">
      <Link to="/" className="text-blue-400">Back to dashboard</Link>
      <h1 className="mt-4 text-2xl font-semibold text-cyan-400">Analysis History</h1>
      {error && <p role="alert" className="mt-4 text-red-400">{error}</p>}
      {result?.content.length === 0 && <p className="mt-4 text-slate-400">No saved analyses yet.</p>}
      <ul className="mt-4 space-y-2">
        {result?.content.map((a) => (
          <li key={a.id}>
            <Link to={`/analysis/${a.id}`}
              className="block rounded-md border border-slate-800 bg-slate-900 p-3 hover:border-cyan-400">
              <p className="text-blue-400">{a.repository}</p>
              <p className="text-sm text-slate-400">
                {a.baseSha.slice(0, 7)} to {a.targetSha.slice(0, 7)} - {a.changedCount} changed,{' '}
                {a.affectedCount} affected - {new Date(a.createdAt).toLocaleString()}
              </p>
            </Link>
          </li>
        ))}
      </ul>
      {result && result.page.totalPages > 1 && (
        <div className="mt-4 space-x-4 text-blue-400">
          <button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <button disabled={page + 1 >= result.page.totalPages} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </main>
  )
}
