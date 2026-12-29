import { useState } from 'react'
import { api } from '../../lib/api'
import PatchView from './PatchView'
import SaveAnalysisButton from '../analysis/SaveAnalysisButton'
import CallersView from './CallersView'

type FileChange = {
  changeType: string; path: string; oldPath: string | null
  additions: number; deletions: number; patch: string | null; patchOmitted: boolean
}

type FileMethods = {
  path: string; parsed: boolean
  methods: { changeType: string; type: string; signature: string }[]
}

export default function CompareView({ id, base, target }: { id: string; base: string; target: string }) {
  const [files, setFiles] = useState<FileChange[] | null>(null)
  const [methods, setMethods] = useState<FileMethods[] | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function compare() {
    setBusy(true)
    setError('')
    try {
      // The first comparison downloads the repository, so allow more time.
      const res = await api.get<FileChange[]>(`/api/repositories/${id}/compare`, {
        params: { base, target }, timeout: 120000,
      })
      setFiles(res.data)
      const found = await api.get<FileMethods[]>(`/api/repositories/${id}/changed-methods`, {
        params: { base, target }, timeout: 120000,
      })
      setMethods(found.data)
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
        {busy ? 'Comparing...' : 'Compare'}
      </button>
      {error && <p role="alert" className="mt-2 text-red-400">{error}</p>}
      {files && (
        <p className="mt-3 text-slate-400">
          {files.length} files changed,{' '}
          <span className="text-green-400">+{files.reduce((n, f) => n + f.additions, 0)}</span>{' '}
          <span className="text-red-400">-{files.reduce((n, f) => n + f.deletions, 0)}</span>
        </p>
      )}
      {methods && (
        <div className="mt-3 rounded-md border border-slate-800 bg-slate-900 p-3 text-sm">
          <h2 className="font-semibold text-cyan-400">Changed Java methods</h2>
          {methods.length === 0 && <p className="text-slate-400">No Java methods changed.</p>}
          {methods.map((file) => (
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
      )}
      {files && <CallersView id={id} base={base} target={target} />}
      {files && <SaveAnalysisButton id={id} base={base} target={target} />}
      <h2 className="mt-4 font-semibold">Files</h2>
      {files?.map((f) => (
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
    </section>
  )
}



