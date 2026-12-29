import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '../../lib/api'
import RemoveRepository from './RemoveRepository'

vi.mock('../../lib/api', () => ({ api: { delete: vi.fn(() => Promise.resolve()) } }))

afterEach(cleanup)

test('asks before removing', () => {
  render(<MemoryRouter><RemoveRepository id="7" /></MemoryRouter>)

  fireEvent.click(screen.getByText('Remove from CodeScope'))
  expect(api.delete).not.toHaveBeenCalled()
  fireEvent.click(screen.getByText('Yes, remove'))
  expect(api.delete).toHaveBeenCalledWith('/api/repositories/7')
})
