import { expect, test, type Page } from '@playwright/test'
import { accounts } from '../support/accounts'
import { login } from '../support/login'

const DRIVER_NAME = 'Vlad Mureșan'

/**
 * Types into an address search and picks the suggestion containing the expected street text in
 * Cluj-Napoca. The geocoder also returns same-named places in other towns, so the first option is
 * not reliable.
 */
async function pickAddress(page: Page, field: 'Origin' | 'Destination', query: string, expected: string): Promise<string> {
  // The suggestions render in a popup outside the dialog, so they are looked up on the page.
  await page.getByLabel(`${field} address`).fill(query)
  const option = page.getByRole('option').filter({ hasText: expected }).filter({ hasText: 'Cluj-Napoca' }).first()
  await expect(option).toBeVisible({ timeout: 15_000 })
  const label = (await option.innerText()).trim()
  await option.click()
  await expect(page.getByLabel(`${field} address`)).toHaveValue(label)
  return label
}

/** The number in the "Completed rides" tile of the dispatcher dashboard. */
async function completedRides(page: Page): Promise<number> {
  await page.goto('/dashboard')
  const tile = page.getByText('Completed rides', { exact: true }).locator('xpath=../..')
  await expect(tile.locator('p').last()).toHaveText(/^\d+$/)
  return Number(await tile.locator('p').last().innerText())
}

/**
 * Leaves driver3 free: a ride left over from an earlier, interrupted run is started if needed and
 * waited out, so the assignment in the test cannot be refused.
 */
async function clearDriver3(page: Page): Promise<void> {
  await page.goto('/ride')
  const noRide = page.getByText('No ride assigned.')
  const start = page.getByRole('button', { name: 'Start ride' })
  await expect(noRide.or(start).or(page.getByRole('progressbar', { name: 'Distance driven' }))).toBeVisible()
  if (await start.isVisible()) await start.click()
  await expect(noRide).toBeVisible({ timeout: 120_000 })
}

test('ride lifecycle: create, assign, drive, notify, history, stats', async ({ browser }) => {
  const dispatcherContext = await browser.newContext()
  const driverContext = await browser.newContext()
  const dispatcher = await dispatcherContext.newPage()
  const driver = await driverContext.newPage()

  try {
    await login(driver, accounts.driver3)
    await clearDriver3(driver)

    await login(dispatcher, accounts.dispatcher)
    const completedBefore = await completedRides(dispatcher)

    // 1. The dispatcher creates the ride.
    await dispatcher.goto('/rides')
    await dispatcher.getByRole('button', { name: 'New ride' }).click()
    const form = dispatcher.getByRole('dialog', { name: 'New ride' })
    const originLabel = await pickAddress(dispatcher, 'Origin', 'Piata Unirii Cluj', 'Unirii')
    const destinationLabel = await pickAddress(dispatcher, 'Destination', 'Piata Mihai Viteazul Cluj', 'Mihai Viteazu')
    await form.getByRole('button', { name: 'Next' }).click()
    await expect(form.getByText(/km/)).toBeVisible({ timeout: 20_000 })
    await form.getByRole('button', { name: 'Save' }).click()
    await expect(form).toBeHidden()

    // 2. The dispatcher assigns the first suggested truck and driver3.
    const plannedRow = dispatcher
      .getByRole('row')
      .filter({ hasText: originLabel })
      .filter({ hasText: destinationLabel })
      .filter({ hasText: 'Planned' })
      .first()
    await plannedRow.getByRole('button', { name: 'Assign' }).click()
    const assign = dispatcher.getByRole('dialog', { name: 'Assign truck and driver' })
    const firstSuggestion = assign.getByRole('list', { name: 'Suggested trucks' }).getByRole('button').first()
    await expect(firstSuggestion).toBeVisible()
    const plate = (await firstSuggestion.innerText()).match(/CJ-[A-Z0-9-]+/)?.[0]
    expect(plate, 'a suggested truck plate').toBeTruthy()
    await firstSuggestion.click()
    await assign.getByLabel('Driver').click()
    await dispatcher.getByRole('option', { name: new RegExp(DRIVER_NAME) }).click()
    await assign.getByRole('button', { name: 'Save' }).click()
    await expect(assign).toBeHidden()
    await expect(
      dispatcher.getByRole('row').filter({ hasText: originLabel }).filter({ hasText: destinationLabel }).filter({ hasText: plate! }).first(),
    ).toBeVisible()

    // 3. driver3 sees the ride and starts it.
    await driver.goto('/ride')
    await expect(driver.getByText(originLabel)).toBeVisible()
    await driver.getByRole('button', { name: 'Start ride' }).click()

    // 4. The dispatcher is told the ride started.
    await expect(dispatcher.getByText('Ride started')).toBeVisible({ timeout: 15_000 })

    // 5. The truck moves: the distance driven changes between two readings 3 s apart.
    const progress = driver.getByRole('progressbar', { name: 'Distance driven' })
    await expect(progress).toBeVisible()
    const driven = () => progress.getAttribute('aria-valuenow')
    const first = await driven()
    await expect.poll(driven, { timeout: 30_000, intervals: [3_000] }).not.toBe(first)

    // 6. The dispatcher is told the ride completed and opens it from the notification.
    const toast = dispatcher.getByRole('button', { name: /Ride completed/ })
    await expect(toast).toBeVisible({ timeout: 60_000 })
    await toast.click()
    const view = dispatcher.getByRole('dialog')
    await expect(view).toContainText(originLabel)
    await expect(view.getByText('Driven path')).toBeVisible()
    await expect(view.locator('canvas.mapboxgl-canvas')).toBeVisible()
    await view.getByRole('button', { name: 'Close' }).click()

    // 7. The ride is in driver3's history.
    await driver.goto('/history')
    await expect(driver.getByRole('list', { name: 'Completed rides' }).getByRole('button').first()).toContainText(originLabel)

    // 8. The completed count went up by one.
    expect(await completedRides(dispatcher)).toBe(completedBefore + 1)
  } finally {
    await dispatcherContext.close()
    await driverContext.close()
  }
})
