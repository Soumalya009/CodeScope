import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '../../lib/api'
import RepositoryPage from './RepositoryPage'

const commit = (n: number) => ({
  sha: String(n).padStart(40, '0'),
  commit: { message: `change ${n}`, author: { name: 'dev', date: '2027-01-01T00:00:00Z' } },
})

vi.mock('../auth/AuthContext', () => {
  const auth = { user: { id: '1' }, loading: false }
  return { useAuth: () => auth }
})

vi.mock('../../lib/api', () => ({ api: { get: vi.fn() } }))

afterEach(cleanup)

test('loads older commits', async () => {
  vi.mocked(api.get).mockImplementation(async (url, config) => {
    if (url.endsWith('/branches')) return { data: [{ name: 'main' }] }
    if (!url.endsWith('/commits')) return { data: { fullName: 'a/b', defaultBranch: 'main' } }
    return (config?.params as { page?: number }).page === 2
      ? { data: [commit(21)] }
      : { data: Array.from({ length: 20 }, (_, i) => commit(i + 1)) }
  })
  render(<MemoryRouter><RepositoryPage /></MemoryRouter>)

  fireEvent.click(await screen.findByText('Load older commits'))

  expect(await screen.findByText('change 21')).toBeTruthy()
  expect(screen.getByText('change 1')).toBeTruthy()
  // A short page means there is nothing older left.
  expect(screen.queryByText('Load older commits')).toBeNull()
})
