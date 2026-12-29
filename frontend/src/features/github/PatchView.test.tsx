import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import PatchView from './PatchView'

afterEach(cleanup)

test('shows changed lines without the file header', () => {
  render(<PatchView patch={'--- a/A.java\n+++ b/A.java\n@@ -1 +1 @@\n-old\n+new'} />)

  expect(screen.getByText('+new')).toBeTruthy()
  expect(screen.getByText('-old')).toBeTruthy()
  expect(screen.queryByText('+++ b/A.java')).toBeNull()
})
