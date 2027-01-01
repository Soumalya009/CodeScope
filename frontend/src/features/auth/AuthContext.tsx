import { createContext, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { api, refreshSession, SESSION_EXPIRED, setAccessToken } from '../../lib/api'

export type User = { id: string; email: string; displayName: string; role: string }

type Auth = {
  user: User | null
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  loginWithGoogle: (credential: string) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<Auth | null>(null)

async function loadUser() {
  return (await api.get<User>('/api/users/me')).data
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    async function restore() {
      if (await refreshSession()) setUser(await loadUser())
    }
    restore()
      .catch(() => setUser(null))
      .finally(() => setLoading(false))

    const expired = () => setUser(null)
    window.addEventListener(SESSION_EXPIRED, expired)
    return () => window.removeEventListener(SESSION_EXPIRED, expired)
  }, [])

  async function login(email: string, password: string) {
    const res = await api.post<{ accessToken: string }>('/api/auth/login', { email, password })
    setAccessToken(res.data.accessToken)
    setUser(await loadUser())
  }

  async function loginWithGoogle(credential: string) {
    const res = await api.post<{ accessToken: string }>('/api/auth/google', { credential })
    setAccessToken(res.data.accessToken)
    setUser(await loadUser())
  }

  async function logout() {
    await api.post('/api/auth/logout')
    setAccessToken(null)
    setUser(null)
  }

  return <AuthContext value={{ user, loading, login, loginWithGoogle, logout }}>{children}</AuthContext>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('AuthProvider is missing')
  return auth
}
