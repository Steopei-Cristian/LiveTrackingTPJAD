import { StatsDashboard } from '../features/stats/StatsDashboard'

/**
 * The signed-in driver's own statistics page (`GET /api/stats/me`).
 *
 * @returns The statistics dashboard in driver mode.
 */
export function DriverDashboardPage() {
  return <StatsDashboard mine />
}
