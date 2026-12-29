import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../../lib/api'

type Repo = { id: number; full_name: string; private: boolean; language: string | null }

export default function RepositoryList() {
  const [repos, setRepos] = useState<Repo[] | null>(null)
  const [error, setError] = useState('')
  const navigate = useNavigate()

  useEffect(() => {
    api.get<Repo[]>('/api/github/repositories')
      .then((res) => setRepos(res.data))
      .catch(() => setError('Could not load repositories.'))
  }, [])

  async function open(githubId: number) {
    try {
      const res = await api.post<{ id: string }>('/api/repositories', { githubId })
      navigate(`/repositories/${res.data.id}`)
    } catch {
      setError('Could not open the repository.')
    }
  }

  if (error) return <p role="alert" className="mt-4 text-red-400">{error}</p>
  if (!repos) return <p className="mt-4 text-slate-400">Loading repositories...</p>
  if (repos.length === 0) return <p className="mt-4 text-slate-400">No repositories.</p>

  return (
    <ul className="mt-4 space-y-2">
      {repos.map((repo) => (
        <li key={repo.id}>
          <button onClick={() => open(repo.id)}
            className="w-full rounded-md border border-slate-800 p-3 text-left hover:border-cyan-400">
            <span className="block font-medium text-blue-400">{repo.full_name}</span>
            <span className="text-sm text-slate-400">
              {repo.private ? 'Private' : 'Public'} - {repo.language ?? 'Unknown language'}
            </span>
          </button>
        </li>
      ))}
    </ul>
  )
}
