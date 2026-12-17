import { StatsDashboard } from '../features/stats/StatsDashboard'

/**
 * Dispatcher statistics page: fleet-wide totals with per-truck and per-driver breakdowns.
 *
 * @returns The statistics dashboard in fleet-wide mode.
 */
export function DashboardPage() {
  return <StatsDashboard mine={false} />
}
