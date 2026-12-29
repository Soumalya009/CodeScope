import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import TestsCard from './TestsCard'

vi.mock('../../lib/api', () => ({
  api: {
    get: vi.fn(() => Promise.resolve({
      data: [{ method: 'p.FooTest#works()', strength: 'DIRECT', reason: 'Calls the changed method p.Foo#run().' }],
    })),
  },
}))

afterEach(cleanup)

test('lists a test with its reason', async () => {
  render(<TestsCard id="1" />)

  expect(await screen.findByText('FooTest.works()')).toBeTruthy()
  expect(screen.getByText('Calls the changed method run().')).toBeTruthy()
})
