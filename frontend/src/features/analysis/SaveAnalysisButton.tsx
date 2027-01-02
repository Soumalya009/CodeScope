import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '../../lib/api'

// Remembered while the app is open, so switching tabs cannot save the same thing twice.
const savedAnalyses = new Map<string, string>()

export default function SaveAnalysisButton({ id, base, target }: { id: string; base: string; target: string }) {
  const key = `${id}:${base}:${target}`
  const [savedId, setSavedId] = useState(savedAnalyses.get(key))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function save() {
    setBusy(true)
    setError('')
    try {
      const res = await api.post<{ summary: { id: string } }>('/api/analysis',
        { repositoryId: id, base, target }, { timeout: 120000 })
      savedAnalyses.set(key, res.data.summary.id)
      setSavedId(res.data.summary.id)
    } catch {
      setError('Could not save the analysis.')
    } finally {
      setBusy(false)
    }
  }

  if (savedId) {
    return (
      <p role="status" className="mt-3 text-green-400">
        Analysis saved successfully.{' '}
        <Link to={`/analysis/${savedId}`} className="text-blue-400 underline">View recommended tests</Link>
      </p>
    )
  }

  return (
    <div className="mt-3">
      <button onClick={save} disabled={busy}
        className="rounded-md border border-cyan-400 px-4 py-2 text-cyan-400 disabled:opacity-50">
        {busy ? 'Saving...' : 'Save analysis'}
      </button>
      {error && <p role="alert" className="mt-2 text-red-400">{error}</p>}
    </div>
  )
}
