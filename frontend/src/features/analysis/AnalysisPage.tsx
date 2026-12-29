import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { api } from '../../lib/api'
import { short } from '../github/graphModel'
import ImpactGraph from '../github/ImpactGraph'
import type { Summary } from './HistoryPage'
import RiskCard from './RiskCard'
import TestsCard from './TestsCard'

type Detail = {
  summary: Summary
  changedMethods: string[]
  affected: { method: string; distance: number; reach: number; path: string }[]
  unresolved: number
  skippedFiles: number
}

export default function AnalysisPage() {
  const { id } = useParams()
  const [detail, setDetail] = useState<Detail | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Detail>(`/api/analysis/${id}`)
      .then((res) => setDetail(res.data))
      .catch(() => setError('Could not load this analysis.'))
  }, [id])

  const impacts = detail?.affected.map((a) => ({ ...a, path: a.path.split(' -> ') })) ?? []

  return (
    <main className="max-w-4xl p-8">
      <Link to="/history" className="text-blue-400">Back to history</Link>
      {error && <p role="alert" className="mt-4 text-red-400">{error}</p>}
      {detail && (
        <>
          <h1 className="mt-4 text-2xl font-semibold text-cyan-400">{detail.summary.repository}</h1>
          <p className="text-slate-400">
            {detail.summary.baseSha.slice(0, 7)} to {detail.summary.targetSha.slice(0, 7)}
          </p>
          <RiskCard id={id!} />
          <TestsCard id={id!} />
          <h2 className="mt-6 font-semibold">Changed methods ({detail.changedMethods.length})</h2>
          {detail.changedMethods.map((m) => <p key={m} className="break-all text-sm">{m}</p>)}
          {impacts.length > 0 && <ImpactGraph impacts={impacts} />}
          <h2 className="mt-6 font-semibold">Affected, most important first ({impacts.length})</h2>
          <ol className="list-decimal pl-6 text-sm">
            {impacts.map((i) => (
              <li key={i.method} className="mt-2 break-all">
                <span className="text-blue-400">{short(i.method)}</span> (distance {i.distance})
                <p className="text-slate-400">{i.path.map(short).join(' -> ')}</p>
              </li>
            ))}
          </ol>
          <p className="mt-4 text-sm text-slate-400">
            {detail.unresolved} calls could not be resolved, so this list may be incomplete.
            {detail.skippedFiles > 0 && ` ${detail.skippedFiles} files were skipped.`}
          </p>
        </>
      )}
    </main>
  )
}


