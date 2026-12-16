import { StatsDashboard } from '../features/stats/StatsDashboard'

/** Dispatcher statistics: fleet-wide or one driver. */
export function DashboardPage() {
  return <StatsDashboard mine={false} />
}
