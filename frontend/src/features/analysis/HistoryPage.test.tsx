import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import HistoryPage from './HistoryPage'

vi.mock('../../lib/api', () => ({
  api: { get: vi.fn(() => Promise.resolve({ data: { content: [], page: { totalPages: 0 } } })) },
}))

afterEach(cleanup)

test('says when there is no history', async () => {
  render(<MemoryRouter><HistoryPage /></MemoryRouter>)

  expect(await screen.findByText('No saved analyses yet.')).toBeTruthy()
})
