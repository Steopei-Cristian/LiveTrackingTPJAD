import type { Page } from '@playwright/test'
import type { Account } from './accounts'

/** Signs in through the login form and waits until the app has left the login page. */
export async function login(page: Page, account: Account): Promise<void> {
  await page.goto('/login')
  await page.getByLabel('Email').fill(account.email)
  await page.getByLabel('Password').fill(account.password)
  await page.getByRole('button', { name: 'Log in' }).click()
  await page.waitForURL((url) => !url.pathname.endsWith('/login'))
}
