import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import { useState } from 'react'
import { Page, PageHeader } from '../../components/PageHeader'
import { motion } from '../../theme/tokens'
import { DriverFilter } from './DriverFilter'
import { PerDriverTable } from './PerDriverTable'
import { PerTruckSection } from './PerTruckSection'
import { PeriodSelector } from './PeriodSelector'
import { StatsCharts } from './StatsCharts'
import { StatsTotals } from './StatsTotals'
import type { Period } from './periods'
import { useStats } from './statsApi'

interface StatsDashboardProps {
  /** The driver's own dashboard; otherwise the dispatcher's fleet dashboard. */
  mine: boolean
}

const FALLBACK_NOTE = 'Distances are planned distances; the driven paths could not be loaded.'

export function StatsDashboard({ mine }: StatsDashboardProps) {
  const [period, setPeriod] = useState<Period>({ kind: 'LAST_7' })
  const [driver, setDriver] = useState<{ id: string; name: string } | null>(null)
  const stats = useStats({ period, driverId: driver?.id, mine })

  const subtitle = mine
    ? 'Your completed rides and distance'
    : driver
      ? `Rides and distance for ${driver.name}`
      : 'Rides and distance across the fleet'

  return (
    <Page>
      <PageHeader title="Dashboard" subtitle={subtitle} />
      <Stack spacing={2}>
        <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1.5 }}>
          <PeriodSelector value={period} onChange={setPeriod} />
          {!mine && (
            <Box sx={{ ml: { md: 'auto' } }}>
              <DriverFilter value={driver} onChange={setDriver} />
            </Box>
          )}
        </Stack>
        {stats.isPending && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
            <CircularProgress aria-label="Loading statistics" />
          </Box>
        )}
        {stats.isError && <Alert severity="error">{stats.error.message}</Alert>}
        {stats.data && (
          <Stack
            spacing={2}
            sx={{ opacity: stats.isPlaceholderData ? 0.6 : 1, transition: `opacity ${motion.base}ms ${motion.ease}` }}
          >
            {!stats.data.distanceMeasured && <Alert severity="info">{FALLBACK_NOTE}</Alert>}
            <StatsTotals stats={stats.data} />
            <StatsCharts perDay={stats.data.perDay} />
            {!mine && !driver && (
              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'minmax(0, 2fr) minmax(0, 3fr)' }, gap: 2, alignItems: 'start' }}>
                <PerDriverTable
                  drivers={stats.data.perDriver}
                  onSelect={(row) => setDriver({ id: row.driverId, name: row.name })}
                />
                <PerTruckSection trucks={stats.data.perTruck} />
              </Box>
            )}
          </Stack>
        )}
      </Stack>
    </Page>
  )
}
