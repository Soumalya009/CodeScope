import Loader from '../../components/Loader'
import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Bar, BarChart, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api } from '../../lib/api'
import { short } from '../github/graphModel'

type Row = { id: string; repository: string; created_at: string; score: number | null; level: string | null }
type Data = {
  repositories: number
  analyses: number
  riskDistribution: { level: string; total: number }[]
  recent: Row[]
  highRisk: Row[]
  frequentlyAffected: { method: string; total: number }[]
  activity: { repository: string; total: number }[]
}

const levels = [
  { level: 'LOW', colour: '#4ade80' },
  { level: 'MEDIUM', colour: '#facc15' },
  { level: 'HIGH', colour: '#fb923c' },
  { level: 'CRITICAL', colour: '#f87171' },
]

function Card({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="min-w-0 rounded-xl border border-slate-800 bg-slate-900 p-4">
      <h2 className="mb-3 text-sm font-semibold text-slate-300">{title}</h2>
      {children}
    </section>
  )
}

function Empty() {
  return <p className="text-sm text-slate-400">Nothing to show yet.</p>
}

function Analyses({ rows }: { rows: Row[] }) {
  if (rows.length === 0) return <Empty />
  return (
    <ul className="space-y-2 text-sm">
      {rows.map((r) => (
        <li key={r.id}>
          <Link to={`/analysis/${r.id}`} className="flex justify-between gap-3 hover:text-cyan-400">
            <span className="truncate">{r.repository}</span>
            <span className="shrink-0 text-slate-400">
              {r.level ? `${r.level} ${r.score}` : 'No score'} - {new Date(r.created_at).toLocaleDateString()}
            </span>
          </Link>
        </li>
      ))}
    </ul>
  )
}

export default function DashboardPage() {
  const [data, setData] = useState<Data | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Data>('/api/dashboard')
      .then((res) => setData(res.data))
      .catch(() => setError('Could not load the dashboard.'))
  }, [])

  if (error) return <p role="alert" className="p-8 text-red-400">{error}</p>
  if (!data) return <Loader />

  const chart = levels.map((l) => ({
    ...l, total: data.riskDistribution.find((r) => r.level === l.level)?.total ?? 0,
  }))

  return (
    <main className="space-y-4 p-6">
      <h1 className="text-2xl font-semibold text-cyan-400">Dashboard</h1>
      <div className="grid gap-4 sm:grid-cols-3">
        {[
          ['Connected repositories', data.repositories],
          ['Saved analyses', data.analyses],
          ['High or critical', chart[2].total + chart[3].total],
        ].map(([label, value]) => (
          <Card key={label} title={String(label)}>
            <p className="text-3xl font-semibold">{value}</p>
          </Card>
        ))}
      </div>
      <div className="grid gap-4 lg:grid-cols-2">
        <Card title="Risk distribution">
          {data.riskDistribution.length === 0 ? <Empty /> : (
            <div className="h-56">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chart}>
                  <XAxis dataKey="level" stroke="#aea3cf" fontSize={12} />
                  <YAxis allowDecimals={false} stroke="#aea3cf" fontSize={12} width={30} />
                  <Tooltip cursor={{ fill: '#352a57' }}
                    contentStyle={{ background: '#1e1733', border: '1px solid #4a3b75' }} />
                  <Bar dataKey="total" name="Analyses">
                    {chart.map((c) => <Cell key={c.level} fill={c.colour} />)}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
        <Card title="High-risk changes"><Analyses rows={data.highRisk} /></Card>
        <Card title="Recent analyses"><Analyses rows={data.recent} /></Card>
        <Card title="Frequently affected methods">
          {data.frequentlyAffected.length === 0 ? <Empty /> : (
            <ul className="space-y-2 text-sm">
              {data.frequentlyAffected.map((m) => (
                <li key={m.method} className="flex justify-between gap-3">
                  <span className="truncate" title={m.method}>{short(m.method)}</span>
                  <span className="shrink-0 text-slate-400">{m.total}</span>
                </li>
              ))}
            </ul>
          )}
        </Card>
        <Card title="Analyses per repository">
          {data.activity.length === 0 ? <Empty /> : (
            <ul className="space-y-2 text-sm">
              {data.activity.map((a) => (
                <li key={a.repository} className="flex justify-between gap-3">
                  <span className="truncate">{a.repository}</span>
                  <span className="shrink-0 text-slate-400">{a.total}</span>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </main>
  )
}
