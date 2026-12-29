import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import RiskCard from './RiskCard'

vi.mock('../../lib/api', () => ({
  api: {
    get: vi.fn(() => Promise.resolve({
      data: {
        score: 42, level: 'MEDIUM', modelVersion: 'heuristic-1.0',
        createdAt: '2026-12-29T00:00:00Z', factors: [],
      },
    })),
  },
}))

afterEach(cleanup)

test('shows the level and score', async () => {
  render(<RiskCard id="1" />)

  expect(await screen.findByText('MEDIUM risk: 42 / 100')).toBeTruthy()
})
