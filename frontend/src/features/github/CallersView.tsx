import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import ImpactGraph from './ImpactGraph'

type Impact = { method: string; distance: number; path: string[] }
type Report = { impacts: Impact[]; unresolved: number; skippedFiles: number }

// Drop the package name so the list is easier to read.
function short(method: string) {
  const [type, signature] = method.split('#')
  return `${type.split('.').pop()}.${signature}`
}

export default function CallersView({ id, base, target }: { id: string; base: string; target: string }) {
  const [report, setReport] = useState<Report | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Report>(`/api/repositories/${id}/callers`, { params: { base, target }, timeout: 120000 })
      .then((res) => setReport(res.data))
      .catch(() => setError('Could not analyse the impact.'))
  }, [id, base, target])

  const groups = [
    { title: 'Directly affected', items: report?.impacts.filter((i) => i.distance === 1) ?? [] },
    { title: 'Indirectly affected', items: report?.impacts.filter((i) => i.distance > 1) ?? [] },
  ]

  return (
    <div className="mt-3 rounded-md border border-slate-800 bg-slate-900 p-3 text-sm">
      <h2 className="font-semibold text-cyan-400">Impact of this change</h2>
      {error && <p role="alert" className="text-red-400">{error}</p>}
      {!report && !error && <p className="text-slate-400">Analysing impact...</p>}
      {report && report.impacts.length > 0 && <ImpactGraph impacts={report.impacts} />}
      {report && groups.map((group) => (
        <div key={group.title} className="mt-3">
          <h3 className="font-semibold">{group.title} ({group.items.length})</h3>
          {group.items.map((impact) => (
            <div key={impact.method} className="mt-1 break-all">
              <p className="text-blue-400" title={impact.method}>{short(impact.method)}</p>
              <p className="pl-4 text-slate-400">{impact.path.map(short).join(' -> ')}</p>
            </div>
          ))}
        </div>
      ))}
      {report && (
        <p className="mt-3 text-slate-400">
          {report.unresolved} calls could not be resolved, so this list may be incomplete.
          {report.skippedFiles > 0 && ` ${report.skippedFiles} files were skipped.`}
        </p>
      )}
    </div>
  )
}

