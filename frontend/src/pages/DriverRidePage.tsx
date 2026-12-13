import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { QueryClientContext } from '@tanstack/react-query'
import { useContext } from 'react'
import { CurrentRide } from '../features/rides/CurrentRide'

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
