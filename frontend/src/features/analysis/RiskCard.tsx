import { useEffect, useState } from 'react'
import { api } from '../../lib/api'

type Risk = {
  score: number; level: string; modelVersion: string; createdAt: string
  factors: { name: string; points: number; maxPoints: number; detail: string }[]
}

const colours: Record<string, string> = {
  LOW: 'text-green-400', MEDIUM: 'text-yellow-400',
  HIGH: 'text-orange-400', CRITICAL: 'text-red-400',
}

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

  return (
    <section className="mt-4 rounded-md border border-slate-800 bg-slate-900 p-4">
      <p className={`text-2xl font-semibold ${colours[risk.level] ?? ''}`}>
        {risk.level} risk: {risk.score} / 100
      </p>
      <ul className="mt-3 space-y-2 text-sm">
        {risk.factors.map((f) => (
          <li key={f.name}>
            <div className="flex justify-between">
              <span>{f.name}</span>
              <span>{f.points} / {f.maxPoints}</span>
            </div>
            <progress value={f.points} max={f.maxPoints} aria-label={f.name} className="h-2 w-full accent-orange-400" />
            <p className="text-slate-400">{f.detail}</p>
          </li>
        ))}
      </ul>
      <p className="mt-3 text-xs text-slate-400">
        Rule-based estimate ({risk.modelVersion}), not tested against real defects. Calculated{' '}
        {new Date(risk.createdAt).toLocaleString()}.
      </p>
    </section>
  )
}
