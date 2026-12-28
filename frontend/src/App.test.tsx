import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import App from './App'

// Pretend nobody is logged in; no real backend is needed.
vi.mock('axios', () => ({
  default: {
    post: vi.fn(() => Promise.reject(new Error('no session'))),
    get: vi.fn(),
    isAxiosError: () => false,
  },
}))

afterEach(cleanup)

function open(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}

test('private page sends visitors to sign in', async () => {
  open('/')
  expect(await screen.findByRole('heading', { name: 'Sign in to CodeScope' })).toBeTruthy()
})

test('sign in checks the email', async () => {
  open('/login')
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect(await screen.findByText('Enter a valid email')).toBeTruthy()
})

test('registration requires a long enough password', async () => {
  open('/register')
  fireEvent.click(screen.getByRole('button', { name: 'Register' }))
  expect(await screen.findByText('Use at least 8 characters')).toBeTruthy()
})
