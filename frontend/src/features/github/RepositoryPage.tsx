import { useEffect, useState } from 'react'
import { Link, Navigate, useParams } from 'react-router'
import { api } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'

type Repo = { fullName: string; defaultBranch: string }
type Commit = { sha: string; commit: { message: string; author: { name: string; date: string } } }

export default function RepositoryPage() {
  const { id } = useParams()
  const { user, loading } = useAuth()
  const [repo, setRepo] = useState<Repo | null>(null)
  const [branches, setBranches] = useState<{ name: string }[]>([])
  const [branch, setBranch] = useState('')
  const [commits, setCommits] = useState<Commit[] | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!user) return
    Promise.all([
      api.get<Repo>(`/api/repositories/${id}`),
      api.get<{ name: string }[]>(`/api/repositories/${id}/branches`),
    ])
      .then(([r, b]) => {
        setRepo(r.data)
        setBranches(b.data)
        setBranch(r.data.defaultBranch)
      })
      .catch(() => setError('Could not load the repository.'))
  }, [id, user])

  useEffect(() => {
    if (!branch) return
    let current = true
    api.get<Commit[]>(`/api/repositories/${id}/commits`, { params: { branch } })
      .then((res) => current && setCommits(res.data))
      .catch(() => current && setError('Could not load commits.'))
    return () => {
      current = false
    }
  }, [id, branch])

  if (loading) return <p className="p-8">Loading...</p>
  if (!user) return <Navigate to="/login" replace />

  return (
    <main className="max-w-3xl p-8">
      <Link to="/" className="text-blue-400">Back to dashboard</Link>
      <h1 className="mt-4 text-2xl font-semibold text-cyan-400">{repo?.fullName ?? 'Repository'}</h1>
      {error && <p role="alert" className="mt-4 text-red-400">{error}</p>}
      <label className="mt-4 block text-sm">
        Branch
        <select value={branch}
          onChange={(e) => { setCommits(null); setBranch(e.target.value) }}
          className="ml-2 rounded-md border border-slate-700 bg-slate-900 px-3 py-1">
          {branches.map((b) => <option key={b.name}>{b.name}</option>)}
        </select>
      </label>
      {!commits && !error && <p className="mt-4 text-slate-400">Loading commits...</p>}
      <ul className="mt-4 space-y-2">
        {commits?.map((c) => (
          <li key={c.sha} className="rounded-md border border-slate-800 bg-slate-900 p-3">
            <p>{c.commit.message.split('\n')[0]}</p>
            <p className="text-sm text-slate-400">
              <code>{c.sha.slice(0, 7)}</code> - {c.commit.author.name} -{' '}
              {new Date(c.commit.author.date).toLocaleString()}
            </p>
          </li>
        ))}
      </ul>
    </main>
  )
}
