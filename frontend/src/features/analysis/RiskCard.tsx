import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import RiskBars from './RiskBars'
import type { Risk } from './RiskBars'

export default function RiskCard({ id }: { id: string }) {
  const [risk, setRisk] = useState<Risk | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Risk>(`/api/analysis/${id}/risk`)
      .then((res) => setRisk(res.data))
      .catch((e) => setError(e?.response?.status === 404
        ? 'This analysis has no risk score. Save a new analysis to get one.'
        : 'Could not load the risk score.'))
  }, [id])

  if (error) return <p className="mt-4 text-slate-400">{error}</p>
  if (!risk) return <p className="mt-4 text-slate-400">Loading risk...</p>

  return <RiskBars risk={risk} />
}
