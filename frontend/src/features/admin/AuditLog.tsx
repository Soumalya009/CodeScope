import { useEffect, useState } from 'react'
import { api } from '../../lib/api'

type Entry = { id: number; action: string; status: number; created_at: string; email: string | null }

export default function AuditLog() {
  const [entries, setEntries] = useState<Entry[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
api.get<{ entries?: Entry[] }>('/api/admin/audit-logs')
      .then((res) => setEntries(res.data.entries ?? []))
      .catch(() => setError('Could not load the audit log.'))
  }, [])

  return (
    <section className="overflow-x-auto rounded-xl border border-slate-800 bg-slate-900 p-4">
      <h2 className="font-semibold">Recent activity</h2>
      {error && <p role="alert" className="text-red-400">{error}</p>}
      <table className="mt-2 w-full text-left text-sm">
        <tbody>
          {entries.map((e) => (
            <tr key={e.id} className="border-t border-slate-800">
              <td className="py-2 pr-3 text-slate-400">{new Date(e.created_at).toLocaleString()}</td>
              <td className="py-2 pr-3">{e.action}</td>
              <td className={`py-2 pr-3 ${e.status < 400 ? 'text-green-400' : 'text-red-400'}`}>
                {e.status < 400 ? 'Succeeded' : `Failed (${e.status})`}
              </td>
              <td className="py-2">{e.email ?? 'Unknown'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
