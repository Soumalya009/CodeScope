import { expect, test } from '@playwright/test'

test('a new user can register, move around, log out and sign in again', async ({ page }) => {
  const email = `e2e-${Date.now()}@example.com`
  const password = 'e2e-test-password'
  const heading = (name: string) => page.getByRole('heading', { name, exact: true })

  await page.goto('/')
  await expect(heading('Sign in to CodeScope')).toBeVisible()

  await page.getByRole('link', { name: 'Create an account' }).click()
  await page.getByLabel('Name').fill('E2E Tester')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Register' }).click()
  await expect(heading('Dashboard')).toBeVisible()

  await page.getByRole('link', { name: 'Repositories' }).click()
  await expect(page.getByRole('button', { name: 'Connect GitHub' })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Admin' })).toHaveCount(0)

  // A full reload must keep the user signed in.
  await page.reload()
  await expect(heading('Repositories')).toBeVisible()

  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(heading('Sign in to CodeScope')).toBeVisible()

  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page.getByText('E2E Tester')).toBeVisible()
})
