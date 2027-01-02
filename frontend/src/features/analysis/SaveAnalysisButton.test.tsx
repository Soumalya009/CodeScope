import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import SaveAnalysisButton from './SaveAnalysisButton'

vi.mock('../../lib/api', () => ({
  api: { post: vi.fn(() => Promise.resolve({ data: { summary: { id: '9' } } })) },
}))

afterEach(cleanup)

test('confirms the save and does not offer it twice', async () => {
  const view = <MemoryRouter><SaveAnalysisButton id="1" base="a" target="b" /></MemoryRouter>
  render(view)
  fireEvent.click(screen.getByRole('button', { name: 'Save analysis' }))
  expect(await screen.findByText(/saved successfully/)).toBeTruthy()

  cleanup()
  render(view)
  expect(screen.queryByRole('button', { name: 'Save analysis' })).toBeNull()
})
