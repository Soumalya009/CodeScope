import axios from 'axios'
import type { AxiosError, InternalAxiosRequestConfig } from 'axios'

export const SESSION_EXPIRED = 'codescope:session-expired'

// Kept in memory only, so it is never written to browser storage.
let accessToken: string | null = null

export function setAccessToken(token: string | null) {
  accessToken = token
}

export const api = axios.create({ timeout: 10000 })

async function requestNewToken(): Promise<boolean> {
  try {
    const res = await api.post<{ accessToken: string }>('/api/auth/refresh')
    accessToken = res.data.accessToken
    return true
  } catch {
    accessToken = null
    return false
  }
}

// A refresh token works only once, so only one request (and one tab) may use it at a time.
async function refreshWithLock(): Promise<boolean> {
  if (!navigator.locks) return requestNewToken()
  return await navigator.locks.request('codescope-refresh', requestNewToken)
}

let refreshing: Promise<boolean> | null = null

export function refreshSession() {
  refreshing ??= refreshWithLock().finally(() => {
    refreshing = null
  })
  return refreshing
}

api.interceptors.request.use((config) => {
  if (accessToken && !config.url?.startsWith('/api/auth/')) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

api.interceptors.response.use(undefined, async (error: AxiosError) => {
  const config = error.config as (InternalAxiosRequestConfig & { retried?: boolean }) | undefined
  if (error.response?.status !== 401 || !config || config.retried || config.url?.startsWith('/api/auth/')) {
    throw error
  }
  config.retried = true
  const alreadyRenewed = accessToken && config.headers.Authorization !== `Bearer ${accessToken}`
  if (!alreadyRenewed && !(await refreshSession())) {
    window.dispatchEvent(new Event(SESSION_EXPIRED))
    throw error
  }
  return api(config)
})
