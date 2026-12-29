import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import DashboardPage from './DashboardPage'

vi.mock('../../lib/api', () => ({
  api: {
    get: vi.fn(() => Promise.resolve({
      data: {
        repositories: 1, analyses: 0, riskDistribution: [], recent: [],
        highRisk: [], frequentlyAffected: [], activity: [],
      },
    })),
  },
}))

afterEach(cleanup)

test('handles an account with no analyses', async () => {
  render(<MemoryRouter><DashboardPage /></MemoryRouter>)

  expect(await screen.findByText('Connected repositories')).toBeTruthy()
  expect(screen.getAllByText('Nothing to show yet.').length).toBeGreaterThan(0)
})
