import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { QueryClientContext } from '@tanstack/react-query'
import { useContext } from 'react'
import { CurrentRide } from '../features/rides/CurrentRide'

/**
 * Driver home: the driver's current ride, with the start and live progress controls. Renders only a
 * heading when no React Query client is provided (isolated rendering in tests).
 *
 * @returns The current-ride view.
 */
export function DriverRidePage() {
  const queryClient = useContext(QueryClientContext)
  if (!queryClient) {
    return (
      <Box sx={{ p: 3 }}>
        <Typography variant="h5" component="h1">
          Current ride
        </Typography>
      </Box>
    )
  }
  return <CurrentRide />
}
