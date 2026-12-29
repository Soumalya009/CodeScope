import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../../lib/api'

export default function SaveAnalysisButton({ id, base, target }: { id: string; base: string; target: string }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const navigate = useNavigate()

  async function save() {
    setBusy(true)
    setError('')
    try {
      const res = await api.post<{ summary: { id: string } }>('/api/analysis',
        { repositoryId: id, base, target }, { timeout: 120000 })
      navigate(`/analysis/${res.data.summary.id}`)
    } catch {
      setError('Could not save the analysis.')
      setBusy(false)
    }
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
