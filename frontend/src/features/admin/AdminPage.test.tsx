import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import AdminPage from './AdminPage'

vi.mock('../../lib/api', () => ({
  api: {
    get: vi.fn((url: string) => Promise.resolve({
      data: url.endsWith('statistics')
        ? { users: 7, repositories: 1, analyses: 3, github_connections: 1 }
        : { content: [{ id: '1', email: 'a@b.com', displayName: 'A', role: 'ADMIN' }], page: { totalPages: 1 } },
    })),
  },
}))

afterEach(cleanup)

test('shows statistics and users', async () => {
  render(<AdminPage />)

  expect(await screen.findByText('a@b.com')).toBeTruthy()
  expect(await screen.findByText('7')).toBeTruthy()
})
