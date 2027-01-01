import Loader from '../../components/Loader'
import { useEffect, useRef, useState } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router'
import { api } from '../../lib/api'
import { useAuth } from '../auth/AuthContext'

export default function GithubCallbackPage() {
  const { user, loading } = useAuth()
  const [params] = useSearchParams()
  const [error, setError] = useState('')
  const [done, setDone] = useState(false)
  const sent = useRef(false)

  useEffect(() => {
    // The code from GitHub works only once, so send it only once.
    if (!user || sent.current) return
    sent.current = true
    api.get('/api/github/callback', {
      params: { code: params.get('code'), state: params.get('state') },
    })
      .then(() => setDone(true))
      .catch(() => setError('GitHub could not be connected. Please try again.'))
  }, [user, params])

  if (loading) return <Loader />
  if (!user) return <Navigate to="/login" replace />
  if (done) return <Navigate to="/" replace />

  return (
    <main className="p-8">
      <p>{error || 'Connecting to GitHub...'}</p>
      {error && <Link className="text-blue-400" to="/">Back to dashboard</Link>}
    </main>
  )
}
