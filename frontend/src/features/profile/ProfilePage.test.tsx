import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import ProfilePage from './ProfilePage'

vi.mock('../../lib/api', () => ({ api: { put: vi.fn() } }))
vi.mock('../auth/AuthContext', () => ({
  useAuth: () => ({ user: { email: 'a@b.com', role: 'DEVELOPER', displayName: 'A' }, logout: vi.fn() }),
}))

afterEach(cleanup)

test('checks that the new passwords match', async () => {
  render(<ProfilePage />)
  fireEvent.change(screen.getByLabelText(/^New password/), { target: { value: 'password-one' } })
  fireEvent.change(screen.getByLabelText(/^Repeat new password/), { target: { value: 'password-two' } })
  fireEvent.click(screen.getByRole('button', { name: 'Change password' }))

  expect(await screen.findByText('Passwords do not match')).toBeTruthy()
})
