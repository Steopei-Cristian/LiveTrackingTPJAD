import { expect, test } from '@playwright/test'
import { accounts } from '../support/accounts'
import { login } from '../support/login'

test.describe('authentication and roles', () => {
  test('dispatcher lands on the map', async ({ page }) => {
    await login(page, accounts.dispatcher)
    await expect(page).toHaveURL(/\/map$/)
  })

  test('driver lands on their ride', async ({ page }) => {
    await login(page, accounts.driver1)
    await expect(page).toHaveURL(/\/ride$/)
  })

  test('wrong password shows an error', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('Email').fill(accounts.dispatcher.email)
    await page.getByLabel('Password').fill('definitely-not-the-password')
    await page.getByRole('button', { name: 'Log in' }).click()
    await expect(page.getByText('Invalid email or password.')).toBeVisible()
    await expect(page).toHaveURL(/\/login$/)
  })

  test('driver cannot open vehicles', async ({ page }) => {
    await login(page, accounts.driver1)
    await page.goto('/vehicles')
    await expect(page).toHaveURL(/\/ride$/)
  })
})
