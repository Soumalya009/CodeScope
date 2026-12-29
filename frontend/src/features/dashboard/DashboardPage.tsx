import { Link, Navigate } from 'react-router'
import { useAuth } from '../auth/AuthContext'
import GithubCard from '../github/GithubCard'

export default function DashboardPage() {
  const { user, loading, logout } = useAuth()

  if (loading) return <p className="p-8">Loading...</p>
  if (!user) return <Navigate to="/login" replace />

  return (
    <main className="p-8">
      <h1 className="text-2xl font-semibold text-cyan-400">Welcome, {user.displayName}</h1>
      <p className="mt-2 text-slate-400">{user.email} ({user.role})</p>
      <Link to="/history" className="mt-4 inline-block text-blue-400">Analysis History</Link>
      <GithubCard />
      <button onClick={logout} className="mt-6 rounded-md border border-slate-700 px-4 py-2">
        Log out
      </button>
    </main>
  )
}


