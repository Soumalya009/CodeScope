import { useEffect, useState } from 'react'
import { api } from '../../lib/api'

type Repo = { id: number; full_name: string; private: boolean; language: string | null }

export default function RepositoryList() {
  const [repos, setRepos] = useState<Repo[] | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Repo[]>('/api/github/repositories')
      .then((res) => setRepos(res.data))
      .catch(() => setError('Could not load repositories.'))
  }, [])

  if (error) return <p role="alert" className="mt-4 text-red-400">{error}</p>
  if (!repos) return <p className="mt-4 text-slate-400">Loading repositories...</p>
  if (repos.length === 0) {
    return <p className="mt-4 text-slate-400">No repositories. Check which ones the GitHub App can access.</p>
  }

  return (
    <ul className="mt-4 space-y-2">
      {repos.map((repo) => (
        <li key={repo.id} className="rounded-md border border-slate-800 p-3">
          <p className="font-medium text-blue-400">{repo.full_name}</p>
          <p className="text-sm text-slate-400">
            {repo.private ? 'Private' : 'Public'} - {repo.language ?? 'Unknown language'}
          </p>
        </li>
      ))}
    </ul>
  )
}
