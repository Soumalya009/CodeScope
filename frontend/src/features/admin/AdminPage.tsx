import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import AuditLog from './AuditLog'

type Stats = { users: number; repositories: number; analyses: number; github_connections: number }
type Users = {
  content: { id: string; email: string; displayName: string; role: string }[]
  page: { totalPages: number }
}

export default function AdminPage() {
  const [stats, setStats] = useState<Stats | null>(null)
  const [users, setUsers] = useState<Users | null>(null)
  const [page, setPage] = useState(0)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Stats>('/api/admin/statistics')
      .then((res) => setStats(res.data))
      .catch(() => setError('Could not load admin data.'))
  }, [])

  useEffect(() => {
    api.get<Users>('/api/admin/users', { params: { page } })
      .then((res) => setUsers(res.data))
      .catch(() => setError('Could not load admin data.'))
  }, [page])

  return (
    <main className="space-y-4 p-6">
      <h1 className="text-2xl font-semibold text-cyan-400">Admin</h1>
      {error && <p role="alert" className="text-red-400">{error}</p>}
      {stats && (
        <div className="grid gap-4 sm:grid-cols-4">
          {[
            ['Users', stats.users], ['Repositories', stats.repositories],
            ['Analyses', stats.analyses], ['GitHub connections', stats.github_connections],
          ].map(([label, value]) => (
            <div key={label} className="rounded-xl border border-slate-800 bg-slate-900 p-4">
              <p className="text-sm text-slate-400">{label}</p>
              <p className="text-3xl font-semibold">{value}</p>
            </div>
          ))}
        </div>
      )}
      {users && (
        <div className="overflow-x-auto rounded-xl border border-slate-800 bg-slate-900">
          <table className="w-full text-left text-sm">
            <thead className="text-slate-400">
              <tr><th className="p-3">Name</th><th className="p-3">Email</th><th className="p-3">Role</th></tr>
            </thead>
            <tbody>
              {users.content.map((u) => (
                <tr key={u.id} className="border-t border-slate-800">
                  <td className="p-3">{u.displayName}</td>
                  <td className="p-3">{u.email}</td>
                  <td className="p-3">{u.role}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {users && users.page.totalPages > 1 && (
        <div className="space-x-4 text-blue-400">
          <button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <button disabled={page + 1 >= users.page.totalPages} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
      <AuditLog />
    </main>
  )
}

