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

function title(c: Commit) {
  return c.commit.message.split('\n')[0]
}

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

  const oldAt = commits?.findIndex((c) => c.sha === base) ?? -1
  const newAt = commits?.findIndex((c) => c.sha === target) ?? -1
  const oldCommit = commits?.[oldAt]
  const newCommit = commits?.[newAt]
  // The list is newest first, so a smaller position means a newer commit.
  const reversed = oldAt >= 0 && newAt >= 0 && oldAt < newAt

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
      <div className="sticky top-0 z-10 mt-4 rounded-2xl bg-slate-900 p-4 ring-1 ring-slate-800">
        <div className="flex flex-wrap items-center gap-3">
          {[
            { label: 'Old', commit: oldCommit, clear: () => setBase(''), colour: 'text-blue-400' },
            { label: 'New', commit: newCommit, clear: () => setTarget(''), colour: 'text-cyan-400' },
          ].map((slot) => (
            <div key={slot.label} className="min-w-0 flex-1 basis-52 rounded-xl bg-slate-950 px-3 py-2">
              <p className={`text-xs font-semibold ${slot.colour}`}>{slot.label} version</p>
              {slot.commit ? (
                <p className="flex items-center justify-between gap-2 text-sm">
                  <span className="truncate">{title(slot.commit)}</span>
                  <button onClick={slot.clear} aria-label={`Clear ${slot.label}`} className="text-slate-400">&times;</button>
                </p>
              ) : (
                <p className="text-sm text-slate-400">Choose from the list</p>
              )}
            </div>
          ))}
        </div>
        {reversed && (
          <p className="mt-3 text-sm text-orange-400">
            Old is newer than New.{' '}
            <button onClick={() => { setBase(target); setTarget(base) }} className="underline">Swap them</button>
          </p>
        )}
      </div>
      {base && target && (
        <CompareView key={base + target} id={id!} base={base} target={target} />
      )}
      <ul className="mt-4 space-y-2">
        {commits?.map((c) => (
          <li key={c.sha}
            className={`flex flex-wrap items-center gap-3 rounded-xl bg-slate-900 p-3 ring-1 ${
              c.sha === base ? 'ring-2 ring-blue-400' : c.sha === target ? 'ring-2 ring-cyan-400' : 'ring-slate-800'}`}>
            <div className="min-w-0 flex-1 basis-60">
              <p className="truncate">{title(c)}</p>
              <p className="text-sm text-slate-400">
                <code>{c.sha.slice(0, 7)}</code> - {c.commit.author.name} -{' '}
                {new Date(c.commit.author.date).toLocaleString()}
              </p>
            </div>
            <div className="flex gap-1 rounded-full bg-slate-950 p-1 text-sm">
              <button aria-pressed={c.sha === base}
                onClick={() => { setBase(c.sha); if (target === c.sha) setTarget('') }}
                className={`rounded-full px-4 py-1 ${c.sha === base ? 'bg-blue-400 font-semibold text-slate-950' : 'text-slate-300'}`}>
                Old
              </button>
              <button aria-pressed={c.sha === target}
                onClick={() => { setTarget(c.sha); if (base === c.sha) setBase('') }}
                className={`rounded-full px-4 py-1 ${c.sha === target ? 'bg-cyan-400 font-semibold text-slate-950' : 'text-slate-300'}`}>
                New
              </button>
            </div>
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
