import { defineConfig, devices } from '@playwright/test'

/** The suite drives the running Docker stack; the frontend is served by nginx on port 3000. */
export default defineConfig({
  testDir: './tests',
  workers: 1,
  retries: 0,
  timeout: 120_000,
  expect: { timeout: 10_000 },
  reporter: [['list']],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:3000',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
