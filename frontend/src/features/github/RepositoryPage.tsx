import Loader from '../../components/Loader'
import { useEffect, useRef, useState } from 'react'
import { Link, Navigate, useParams } from 'react-router'
import { api } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'
import CompareView from './CompareView'
import RemoveRepository from './RemoveRepository'

// The backend returns this many commits per page.
const PAGE_SIZE = 20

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
  const [base, setBase] = useState('')
  const [target, setTarget] = useState('')
  const [page, setPage] = useState(1)
  const [hasMore, setHasMore] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  // Goes up when the branch changes, so a late reply for the old branch is ignored.
  const request = useRef(0)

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
    const current = ++request.current
    api.get<Commit[]>(`/api/repositories/${id}/commits`, { params: { branch } })
      .then((res) => {
        if (current !== request.current) return
        setCommits(res.data)
        setPage(1)
        setHasMore(res.data.length === PAGE_SIZE)
      })
      .catch(() => current === request.current && setError('Could not load commits.'))
    return () => {
      request.current++
    }
  }, [id, branch])

  async function loadMore() {
    const current = request.current
    setLoadingMore(true)
    setError('')
    try {
      const res = await api.get<Commit[]>(`/api/repositories/${id}/commits`,
        { params: { branch, page: page + 1 } })
      if (current !== request.current) return
      // New pushes shift the pages, so the same commit can arrive twice.
      setCommits((old) => [...(old ?? []),
        ...res.data.filter((c) => !old?.some((o) => o.sha === c.sha))])
      setPage(page + 1)
      setHasMore(res.data.length === PAGE_SIZE)
    } catch {
      if (current === request.current) setError('Could not load more commits.')
    } finally {
      setLoadingMore(false)
    }
  }

  if (loading) return <Loader />
  if (!user) return <Navigate to="/login" replace />

  return (
    <main className="max-w-3xl p-8">
      <Link to="/" className="text-blue-400">Back to dashboard</Link>
      <h1 className="mt-4 text-2xl font-semibold text-cyan-400">{repo?.fullName ?? 'Repository'}</h1>
      <RemoveRepository id={id!} />
      {error && <p role="alert" className="mt-4 text-red-400">{error}</p>}
      <label className="mt-4 block text-sm">
        Branch
        <select value={branch}
          onChange={(e) => { setCommits(null); setError(''); setBase(''); setTarget(''); setBranch(e.target.value) }}
          className="ml-2 rounded-md border border-slate-700 bg-slate-900 px-3 py-1">
          {branches.map((b) => <option key={b.name}>{b.name}</option>)}
        </select>
      </label>
      {!commits && !error && <p className="mt-4 text-slate-400">Loading commits...</p>}
      <p className="mt-4 text-sm text-slate-400">Pick an Old and a New commit, then compare.</p>
      {base && target && base !== target && (
        <CompareView key={base + target} id={id!} base={base} target={target} />
      )}
      <ul className="mt-4 space-y-2">
        {commits?.map((c) => (
          <li key={c.sha} className="rounded-md border border-slate-800 bg-slate-900 p-3">
            <div className="float-right space-x-3 text-sm">
              <label><input type="radio" name="base" checked={base === c.sha}
                onChange={() => setBase(c.sha)} /> Old</label>
              <label><input type="radio" name="target" checked={target === c.sha}
                onChange={() => setTarget(c.sha)} /> New</label>
            </div>
            <p>{c.commit.message.split('\n')[0]}</p>
            <p className="text-sm text-slate-400">
              <code>{c.sha.slice(0, 7)}</code> - {c.commit.author.name} -{' '}
              {new Date(c.commit.author.date).toLocaleString()}
            </p>
          </li>
        ))}
      </ul>
      {commits && hasMore && (
        <button onClick={loadMore} disabled={loadingMore}
          className="mt-3 text-blue-400 disabled:opacity-50">
          {loadingMore ? 'Loading...' : 'Load older commits'}
        </button>
      )}
    </main>
  )
}
