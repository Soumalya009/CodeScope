import { AxiosError } from 'axios'
import type { InternalAxiosRequestConfig } from 'axios'
import { expect, test } from 'vitest'
import { api, setAccessToken } from './api'

test('renews an expired pass once and retries', async () => {
  let refreshCalls = 0
  api.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
    const reply = (status: number, data: unknown) =>
      ({ status, data, statusText: '', headers: {}, config })
    if (config.url === '/api/auth/refresh') {
      refreshCalls++
      return reply(200, { accessToken: 'new' })
    }
    if (config.headers.Authorization === 'Bearer new') return reply(200, {})
    throw new AxiosError('expired', undefined, config, null, reply(401, {}))
  }
  setAccessToken('old')

  await Promise.all([api.get('/api/users/me'), api.get('/api/users/me')])

  expect(refreshCalls).toBe(1)
})
