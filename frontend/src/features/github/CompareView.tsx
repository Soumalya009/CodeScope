import { useState } from 'react'
import { api } from '../../lib/api'
import SaveAnalysisButton from '../analysis/SaveAnalysisButton'
import CallersView from './CallersView'
import type { Report } from './CallersView'
import PatchView from './PatchView'
import RiskSummary from './RiskSummary'
import type { Risk } from './RiskSummary'

type FileChange = {
  changeType: string; path: string; oldPath: string | null
  additions: number; deletions: number; patch: string | null; patchOmitted: boolean
}

type FileMethods = {
  path: string; parsed: boolean
  methods: { changeType: string; type: string; signature: string }[]
}

type Overview = { files: FileChange[]; methods: FileMethods[]; impact: Report; risk?: Risk }

const TABS = ['Summary', 'Impact', 'Files'] as const

export default function CompareView({ id, base, target }: { id: string; base: string; target: string }) {
  const [result, setResult] = useState<Overview | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [tab, setTab] = useState<(typeof TABS)[number]>('Summary')

  async function compare() {
    setBusy(true)
    setError('')
    try {
      // The first comparison downloads the repository, so allow more time.
      const res = await api.get<Overview>(`/api/repositories/${id}/overview`, {
        params: { base, target }, timeout: 180000,
      })
      setResult(res.data)
    } catch {
      setError('Could not compare these commits.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="mt-4">
      <button onClick={compare} disabled={busy}
        className="rounded-md bg-cyan-500 px-4 py-2 font-semibold text-slate-950 disabled:opacity-50">
        {busy ? 'Analysing...' : 'Compare'}
      </button>
      {error && <p role="alert" className="mt-2 text-red-400">{error}</p>}
      {result && (
        <>
          <div role="tablist" className="mt-4 flex gap-1 rounded-full bg-slate-950 p-1">
            {TABS.map((name) => (
              <button key={name} role="tab" aria-selected={tab === name} onClick={() => setTab(name)}
                className={`flex-1 rounded-full px-4 py-2 text-sm ${
                  tab === name ? 'bg-cyan-400 font-semibold text-slate-950' : 'text-slate-300'}`}>
                {name}
              </button>
            ))}
          </div>

          {tab === 'Summary' && (
            <div role="tabpanel">
              {result.risk && <RiskSummary risk={result.risk} />}
              <div className="mt-3 grid gap-3 sm:grid-cols-3">
                {[
                  ['Files changed', result.files.length],
                  ['Lines added / removed', `+${result.files.reduce((n, f) => n + f.additions, 0)} / -${result.files.reduce((n, f) => n + f.deletions, 0)}`],
                  ['Methods affected', result.impact.impacts.length],
                ].map(([label, value]) => (
                  <div key={label} className="rounded-xl bg-slate-900 p-4 ring-1 ring-slate-800">
                    <p className="text-sm text-slate-400">{label}</p>
                    <p className="text-2xl font-semibold">{value}</p>
                  </div>
                ))}
              </div>
              <p className="mt-3 text-sm text-slate-400">
                Save the analysis to get recommended tests and keep this result.
              </p>
              <SaveAnalysisButton id={id} base={base} target={target} />
            </div>
          )}

          {tab === 'Impact' && (
            <div role="tabpanel">
              <CallersView report={result.impact} />
              <div className="mt-3 rounded-md border border-slate-800 bg-slate-900 p-3 text-sm">
                <h2 className="font-semibold text-cyan-400">Changed Java code</h2>
                {result.methods.length === 0 && <p className="text-slate-400">No Java code changed.</p>}
                {result.methods.map((file) => (
                  <div key={file.path} className="mt-2">
                    <p className="break-all text-slate-400">{file.path}</p>
                    {!file.parsed && <p className="text-red-400">Could not read this file.</p>}
                    {file.methods.map((m) => (
                      <p key={m.type + m.signature} className="break-all">
                        <span className="text-blue-400">{m.changeType}</span> {m.type}.{m.signature}
                      </p>
                    ))}
                  </div>
                ))}
              </div>
            </div>
          )}

          {tab === 'Files' && (
            <div role="tabpanel">
              {result.files.map((f) => (
                <details key={f.path} className="mt-2 rounded-md border border-slate-800 bg-slate-900">
                  <summary className="cursor-pointer p-3 text-sm">
                    <span className="text-blue-400">{f.changeType}</span>{' '}
                    {f.oldPath ? `${f.oldPath} -> ` : ''}{f.path}{' '}
                    <span className="text-green-400">+{f.additions}</span>{' '}
                    <span className="text-red-400">-{f.deletions}</span>
                  </summary>
                  {f.patchOmitted
                    ? <p className="p-3 text-sm text-slate-400">This change is too large to show.</p>
                    : <PatchView patch={f.patch ?? ''} />}
                </details>
              ))}
            </div>
          )}
        </>
      )}
    </section>
  )
}
