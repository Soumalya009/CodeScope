import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import RiskSummary from './RiskSummary'

afterEach(cleanup)

test('shows every factor, like a saved analysis', () => {
  render(<RiskSummary risk={{ score: 12, level: 'LOW', factors: [
    { name: 'Files changed', points: 12, maxPoints: 15, detail: '12 code files' },
    { name: 'Spread', points: 0, maxPoints: 10, detail: 'none' },
  ] }} />)

  expect(screen.getByText('LOW risk: 12 / 100')).toBeTruthy()
  expect(screen.getByText('0 / 10')).toBeTruthy()
})
