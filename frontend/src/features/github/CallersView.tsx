import { useEffect, useState } from 'react'
import { api } from '../../lib/api'

type Report = {
  methods: { method: string; callers: string[] }[]
  unresolved: number
  skippedFiles: number
}

export default function CallersView({ id, base, target }: { id: string; base: string; target: string }) {
  const [report, setReport] = useState<Report | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Report>(`/api/repositories/${id}/callers`, { params: { base, target }, timeout: 120000 })
      .then((res) => setReport(res.data))
      .catch(() => setError('Could not find callers.'))
  }, [id, base, target])

  return (
    <div className="mt-3 rounded-md border border-slate-800 bg-slate-900 p-3 text-sm">
      <h2 className="font-semibold text-cyan-400">Direct callers of changed methods</h2>
      {error && <p role="alert" className="text-red-400">{error}</p>}
      {!report && !error && <p className="text-slate-400">Analysing calls...</p>}
      {report && report.methods.length === 0 && <p className="text-slate-400">No callers found.</p>}
      {report?.methods.map((m) => (
        <div key={m.method} className="mt-2 break-all">
          <p>{m.method}</p>
          {m.callers.map((c) => <p key={c} className="pl-4 text-blue-400">called by {c}</p>)}
        </div>
      ))}
      {report && (
        <p className="mt-2 text-slate-400">
          {report.unresolved} calls could not be resolved (often library calls).
          {report.skippedFiles > 0 && ` ${report.skippedFiles} files were skipped.`}
        </p>
      )}
    </div>
  )
}
