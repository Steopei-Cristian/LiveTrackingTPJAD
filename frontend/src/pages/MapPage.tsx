import LocalShippingIcon from '@mui/icons-material/LocalShipping'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Divider from '@mui/material/Divider'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import Typography from '@mui/material/Typography'
import { QueryClient, QueryClientContext, QueryClientProvider } from '@tanstack/react-query'
import { useContext, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { MapCanvas } from '../features/map/MapCanvas'
import { trucksFromPositions } from '../features/map/fleetMapModels'
import { useMapDrivers, useMapRides, useMapSummary, useMapVehicles } from '../features/map/fleetMapApi'
import { useLiveConnection } from '../features/live/useLiveConnection'
import { useLivePositions } from '../features/live/useLivePositions'

export function MapPage() {
  const inheritedClient = useContext(QueryClientContext)
  const [fallbackClient] = useState(() => new QueryClient({ defaultOptions: { queries: { retry: false } } }))
  if (!inheritedClient) return <QueryClientProvider client={fallbackClient}><FleetMapContent /></QueryClientProvider>
  return <FleetMapContent />
}

function FleetMapContent() {
  const vehicles = useMapVehicles()
  const drivers = useMapDrivers()
  const summary = useMapSummary()
  const rides = useMapRides()
  const positions = useLivePositions()
  const liveState = useLiveConnection()
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [cameraLocked, setCameraLocked] = useState(false)
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedVehicleId = searchParams.get('vehicle')
  const rows = vehicles.data ?? []

  // A notification links here with ?vehicle=<id>: select that truck and lock the camera on it, then
  // drop the parameter so later clicks behave normally. An id that is not in the list is ignored.
  const [appliedVehicleId, setAppliedVehicleId] = useState<string | null>(null)
  if (!requestedVehicleId && appliedVehicleId) {
    setAppliedVehicleId(null)
  } else if (requestedVehicleId && vehicles.data && appliedVehicleId !== requestedVehicleId) {
    setAppliedVehicleId(requestedVehicleId)
    if (vehicles.data.some((vehicle) => vehicle.id === requestedVehicleId)) {
      setSelectedId(requestedVehicleId)
      setCameraLocked(true)
    }
  }
  useEffect(() => {
    if (!requestedVehicleId || !vehicles.data) return
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current)
        next.delete('vehicle')
        return next
      },
      { replace: true },
    )
  }, [requestedVehicleId, vehicles.data, setSearchParams])
  const selectedVehicle = rows.find((vehicle) => vehicle.id === selectedId)
  const selectedRide = useMemo(
    () => (rides.data ?? []).find((ride) => ride.vehicleId === selectedId && ride.status === 'IN_PROGRESS'),
    [rides.data, selectedId],
  )
  const selectedDriver = selectedRide
    ? (drivers.data ?? []).find((driver) => driver.id === selectedRide.driverId)
    : undefined
  const trucks = trucksFromPositions(rows, positions)

  if (vehicles.isLoading || summary.isLoading) {
    return <Box sx={{ p: 3 }}><Typography variant="h4" component="h1" gutterBottom>Live map</Typography><Box sx={{ display: 'flex', justifyContent: 'center', p: 2 }}><CircularProgress aria-label="Loading fleet" /></Box></Box>
  }
  if (vehicles.isError || summary.isError) {
    const error = vehicles.error ?? summary.error
    return <Box sx={{ p: 3 }}><Typography variant="h4" component="h1">Live map</Typography><Typography color="error">{error instanceof Error ? error.message : 'Fleet data could not be loaded.'}</Typography></Box>
  }
  if (!vehicles.data || !summary.data) {
    return <Box sx={{ p: 3 }}><Typography variant="h4" component="h1">Live map</Typography><Typography color="error">Fleet data is incomplete.</Typography></Box>
  }

  return (
    <Box sx={{ height: '100%', minHeight: 520, display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'minmax(0, 1fr) 340px' } }}>
      <MapCanvas
        trucks={trucks}
        route={selectedRide?.route ?? []}
        selectedVehicleId={selectedId}
        cameraLocked={cameraLocked}
        onSelectTruck={(id) => { setSelectedId(id); setCameraLocked(true) }}
        onDragStart={() => setCameraLocked(false)}
        height="100%"
      />
      <Box sx={{ p: 2, overflow: 'auto', borderLeft: { md: 1 }, borderColor: 'divider' }}>
        <Box sx={{ mb: 1, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <Typography variant="h4" component="h1">Live map</Typography>
          <Chip
            size="small"
            color={liveState === 'connected' ? 'success' : 'warning'}
            label={liveState === 'connected' ? 'Live' : liveState === 'connecting' ? 'Connecting…' : 'Reconnecting…'}
            aria-label={`Live connection ${liveState}`}
          />
        </Box>
        <Box sx={{ mb: 2, display: 'flex', gap: 1, flexWrap: 'wrap' }}>
          <Chip label={`Vehicles ${summary.data.vehiclesFree}/${summary.data.vehiclesTotal} free`} />
          <Chip label={`Drivers ${summary.data.driversFree}/${summary.data.driversTotal} free`} />
          <Chip label={`Rides in progress ${summary.data.ridesInProgress}`} />
        </Box>
        <Typography variant="h6">Trucks</Typography>
        <List dense>
          {rows.map((vehicle) => {
            const position = positions.get(vehicle.id)
            return (
              <ListItemButton
                key={vehicle.id}
                selected={vehicle.id === selectedId}
                onClick={() => { setSelectedId(vehicle.id); setCameraLocked(true) }}
              >
                <LocalShippingIcon color={position && !position.stale ? (vehicle.free ? 'success' : 'error') : 'disabled'} sx={{ mr: 1 }} />
                <ListItemText primary={vehicle.plate} secondary={`${vehicle.model}${position?.stale || !position ? ' · position stale' : ''}`} />
                <Chip size="small" label={vehicle.free ? 'Free' : 'Busy'} color={vehicle.free ? 'success' : 'error'} />
              </ListItemButton>
            )
          })}
          {rows.length === 0 && <Typography color="text.secondary" sx={{ px: 2 }}>No vehicles yet.</Typography>}
        </List>
        {selectedVehicle && (
          <Card variant="outlined" sx={{ mt: 1 }}>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <Typography variant="h6">{selectedVehicle.plate}</Typography>
                {cameraLocked && <Button size="small" onClick={() => setCameraLocked(false)}>Unlock</Button>}
              </Box>
              <Typography color="text.secondary">{selectedVehicle.model}</Typography>
              <Divider sx={{ my: 1 }} />
              {selectedRide ? (
                <>
                  <Typography>{selectedRide.origin.label} → {selectedRide.destination.label}</Typography>
                  <Typography color="text.secondary">Driver: {selectedDriver?.name ?? 'Unknown'}</Typography>
                </>
              ) : <Typography color="text.secondary">No ride in progress.</Typography>}
            </CardContent>
          </Card>
        )}
        {liveState !== 'connected' && <Typography role="status" color="text.secondary" sx={{ mt: 2 }}>Live positions are reconnecting.</Typography>}
      </Box>
    </Box>
  )
}
