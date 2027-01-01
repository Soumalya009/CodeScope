import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import axios from 'axios'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import ResetPasswordPage from './ResetPasswordPage'

afterEach(cleanup)

test('sends the token from the link with the new password', async () => {
  const post = vi.spyOn(axios, 'post').mockResolvedValue({})
  render(<MemoryRouter initialEntries={['/reset-password#abc']}><ResetPasswordPage /></MemoryRouter>)

  fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'new-password-1' } })
  fireEvent.click(screen.getByRole('button'))

  expect(await screen.findByText('Your password has been changed.')).toBeTruthy()
  expect(post).toHaveBeenCalledWith('/api/auth/reset-password',
    { token: 'abc', newPassword: 'new-password-1' })
})
