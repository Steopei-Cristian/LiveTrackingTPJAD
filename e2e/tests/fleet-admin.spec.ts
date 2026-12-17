import { expect, test, type Page } from '@playwright/test'
import { accounts } from '../support/accounts'
import { login } from '../support/login'

const suffix = Date.now().toString(36).slice(-4).toUpperCase()

/** The table row that contains the given text. */
function rowWith(page: Page, text: string) {
  return page.getByRole('row').filter({ hasText: text })
}

test.describe('fleet administration', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, accounts.dispatcher)
  })

  test('vehicle: add, edit and delete', async ({ page }) => {
    const plate = `CJ-E2E-${suffix}`
    await page.goto('/vehicles')
    await page.getByRole('button', { name: 'Add vehicle' }).click()

    const dialog = page.getByRole('dialog', { name: 'Add vehicle' })
    await dialog.getByLabel('Plate').fill(plate)
    await dialog.getByLabel('Model').fill('E2E Model 1')
    // The depot is picked by clicking the map; wait for the canvas before clicking it.
    const map = dialog.locator('canvas.mapboxgl-canvas')
    await expect(map).toBeVisible()
    await map.click({ position: { x: 150, y: 120 } })
    await expect(dialog.getByText(/^Depot: /)).toBeVisible()
    await dialog.getByRole('button', { name: 'Save' }).click()

    await expect(rowWith(page, plate)).toContainText('E2E Model 1')

    await rowWith(page, plate).getByRole('button', { name: 'Edit' }).click()
    const edit = page.getByRole('dialog', { name: 'Edit vehicle' })
    await edit.getByLabel('Model').fill('E2E Model 2')
    await edit.getByRole('button', { name: 'Save' }).click()
    await expect(rowWith(page, plate)).toContainText('E2E Model 2')

    await rowWith(page, plate).getByRole('button', { name: 'Delete' }).click()
    await page.getByRole('dialog', { name: 'Delete vehicle' }).getByRole('button', { name: 'Delete' }).click()
    await expect(rowWith(page, plate)).toHaveCount(0)
  })

  test('driver: add, edit and delete', async ({ page }) => {
    const email = `e2e-${suffix.toLowerCase()}@livetracking.test`
    const name = `E2E Driver ${suffix}`
    await page.goto('/drivers')
    await page.getByRole('button', { name: 'Add driver' }).click()

    const dialog = page.getByRole('dialog', { name: 'Add driver' })
    await dialog.getByLabel('Email').fill(email)
    await dialog.getByLabel('Password').fill('e2e-pass-123')
    await dialog.getByLabel('Name').fill(name)
    await dialog.getByLabel('Phone').fill('0700000001')
    await dialog.getByLabel('Licence number').fill(`E2E-${suffix}`)
    await dialog.getByRole('button', { name: 'Save' }).click()

    await expect(rowWith(page, name)).toContainText('0700000001')

    await rowWith(page, name).getByRole('button', { name: 'Edit' }).click()
    const edit = page.getByRole('dialog', { name: 'Edit driver' })
    await edit.getByLabel('Phone').fill('0700000002')
    await edit.getByRole('button', { name: 'Save' }).click()
    await expect(rowWith(page, name)).toContainText('0700000002')

    await rowWith(page, name).getByRole('button', { name: 'Delete' }).click()
    await page.getByRole('dialog').getByRole('button', { name: 'Delete' }).click()
    await expect(rowWith(page, name)).toHaveCount(0)
  })
})
