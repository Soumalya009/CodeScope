import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import RepositoryList from './RepositoryList'

export default function GithubCard() {
  const [login, setLogin] = useState<string | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<{ login: string }>('/api/github/status')
      .then((res) => setLogin(res.data.login))
      .catch(() => setError('Could not check GitHub.'))
  }, [])

  async function connect() {
    setError('')
    try {
      const res = await api.get<{ url: string }>('/api/github/authorize')
      window.location.assign(res.data.url)
    } catch {
      setError('Could not start the GitHub connection.')
    }
  }

  async function disconnect() {
    setError('')
    try {
      await api.delete('/api/github/disconnect')
      setLogin('')
    } catch {
      setError('Could not disconnect.')
    }
  }

  return (
    <section className="mt-6 max-w-md rounded-xl border border-slate-800 bg-slate-900 p-6">
      <h2 className="text-lg font-semibold">GitHub</h2>
      {login === null ? (
        !error && <p className="mt-2 text-slate-400">Checking...</p>
      ) : login ? (
        <>
          <p className="mt-2 text-slate-400">Connected as {login}</p>
          <RepositoryList />
          <button onClick={disconnect} className="mt-4 rounded-md border border-slate-700 px-4 py-2">
            Disconnect
          </button>
        </>
      ) : (
        <button onClick={connect} className="mt-4 rounded-md bg-cyan-500 px-4 py-2 font-semibold text-slate-950">
          Connect GitHub
        </button>
      )}
      {error && <p role="alert" className="mt-2 text-red-400">{error}</p>}
    </section>
  )
}

