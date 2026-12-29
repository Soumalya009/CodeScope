import ImpactGraph from './ImpactGraph'
import { short } from './graphModel'
import type { Impact } from './graphModel'

export type Report = { impacts: Impact[]; unresolved: number; skippedFiles: number }

export default function CallersView({ report }: { report: Report }) {
  const groups = [
    { title: 'Directly affected', items: report.impacts.filter((i) => i.distance === 1) },
    { title: 'Indirectly affected', items: report.impacts.filter((i) => i.distance > 1) },
  ]

  return (
    <div className="mt-3 rounded-md border border-slate-800 bg-slate-900 p-3 text-sm">
      <h2 className="font-semibold text-cyan-400">Impact of this change</h2>
      {report.impacts.length > 0 && <ImpactGraph impacts={report.impacts} />}
      {groups.map((group) => (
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
      <p className="mt-3 text-slate-400">
        {report.unresolved} calls could not be resolved, so this list may be incomplete.
        {report.skippedFiles > 0 && ` ${report.skippedFiles} files were skipped.`}
      </p>
    </div>
  )
}
