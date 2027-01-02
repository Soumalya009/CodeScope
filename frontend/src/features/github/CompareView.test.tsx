import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import CompareView from './CompareView'

vi.mock('../../lib/api', () => ({
  api: {
    get: vi.fn(() => Promise.resolve({
      data: {
        files: [{ changeType: 'MODIFY', path: 'A.java', oldPath: null, additions: 2, deletions: 1, patch: '', patchOmitted: false }],
        methods: [],
        impact: { impacts: [], unresolved: 0, skippedFiles: 0 },
      },
    })),
  },
}))

afterEach(cleanup)

test('shows one section at a time', async () => {
  render(<MemoryRouter><CompareView id="1" base="a" target="b" /></MemoryRouter>)
  fireEvent.click(screen.getByRole('button', { name: 'Compare' }))

  expect(await screen.findByText('+2 / -1')).toBeTruthy()
  expect(screen.queryByText('A.java')).toBeNull()
  fireEvent.click(screen.getByRole('tab', { name: 'Files' }))
  expect(screen.getByText(/A\.java/)).toBeTruthy()
  expect(screen.queryByText('+2 / -1')).toBeNull()
})
