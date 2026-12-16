import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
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

  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h5" component="h1" sx={{ mb: 2 }}>
        Dashboard
      </Typography>
      <Stack spacing={2}>
        <PeriodSelector value={period} onChange={setPeriod} />
        {driver && (
          <Box>
            <Chip label={driver.name} onDelete={() => setDriver(null)} color="primary" />
          </Box>
        )}
        {stats.isPending && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
            <CircularProgress aria-label="Loading statistics" />
          </Box>
        )}
        {stats.isError && <Alert severity="error">{stats.error.message}</Alert>}
        {stats.data && (
          <Stack spacing={2} sx={{ opacity: stats.isPlaceholderData ? 0.6 : 1 }}>
            {!stats.data.distanceMeasured && <Alert severity="info">{FALLBACK_NOTE}</Alert>}
            <StatsTotals stats={stats.data} />
            <StatsCharts perDay={stats.data.perDay} />
            {!mine && !driver && (
              <>
                <PerDriverTable
                  drivers={stats.data.perDriver}
                  onSelect={(row) => setDriver({ id: row.driverId, name: row.name })}
                />
                <PerTruckSection trucks={stats.data.perTruck} />
              </>
            )}
          </Stack>
        )}
      </Stack>
    </Box>
  )
}
