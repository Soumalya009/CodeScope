import axios from 'axios'
import { createContext, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'

export type User = { id: string; email: string; displayName: string; role: string }

type Auth = {
  user: User | null
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<Auth | null>(null)

async function loadUser(accessToken: string) {
  const res = await axios.get<User>('/api/users/me', {
    headers: { Authorization: `Bearer ${accessToken}` },
  })
  return res.data
}

// Shared promise: a refresh token works only once, so never send it twice.
let restoring: Promise<User | null> | null = null

function restoreSession() {
  restoring ??= axios
    .post<{ accessToken: string }>('/api/auth/refresh')
    .then((res) => loadUser(res.data.accessToken))
    .catch(() => null)
  return restoring
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    restoreSession().then((restored) => {
      setUser(restored)
      setLoading(false)
    })
  }, [])

  async function login(email: string, password: string) {
    const res = await axios.post<{ accessToken: string }>('/api/auth/login', { email, password })
    setUser(await loadUser(res.data.accessToken))
  }

  async function logout() {
    await axios.post('/api/auth/logout')
    setUser(null)
  }

  return <AuthContext value={{ user, loading, login, logout }}>{children}</AuthContext>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('AuthProvider is missing')
  return auth
}
