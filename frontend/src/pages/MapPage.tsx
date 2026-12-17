import GpsNotFixedRoundedIcon from '@mui/icons-material/GpsNotFixedRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import { QueryClient, QueryClientContext, QueryClientProvider } from '@tanstack/react-query'
import { type ReactNode, useContext, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { FleetSymbol } from '../components/FleetSymbol'
import { fleetStateOf } from '../components/fleetState'
import { KmScale } from '../components/KmScale'
import { RideStatusChip } from '../components/RideStatusChip'
import { MapCanvas } from '../features/map/MapCanvas'
import { metresAlongRoute } from '../features/map/coordinates'
import { trucksFromPositions } from '../features/map/fleetMapModels'
import { useMapDrivers, useMapRides, useMapSummary, useMapVehicles } from '../features/map/fleetMapApi'
import { useLiveConnection } from '../features/live/useLiveConnection'
import { useLivePositions } from '../features/live/useLivePositions'
import { color, motion, radius, shadow } from '../theme/tokens'

/**
 * Dispatcher live map: fleet counters, the truck list with progress, and a Mapbox map with live
 * truck markers. Reuses the app's React Query client, or creates a private one when rendered
 * without a provider.
 *
 * @returns The map page.
 */
export function MapPage() {
  const inheritedClient = useContext(QueryClientContext)
  const [fallbackClient] = useState(() => new QueryClient({ defaultOptions: { queries: { retry: false } } }))
  if (!inheritedClient) return <QueryClientProvider client={fallbackClient}><FleetMapContent /></QueryClientProvider>
  return <FleetMapContent />
}

/**
 * Page body. Combines the REST data (vehicles, drivers, summary, rides) with live positions from
 * the WebSocket. A notification can deep-link here with `?vehicle=<id>` to select and follow a truck.
 */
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
  const activeRides = new Map((rides.data ?? []).filter((ride) => ride.status === 'IN_PROGRESS' && ride.vehicleId).map((ride) => [ride.vehicleId!, ride]))
  const driverNames = new Map((drivers.data ?? []).map((driver) => [driver.id, driver.name]))

  if (vehicles.isLoading || summary.isLoading) {
    return <MapMessage><CircularProgress aria-label="Loading fleet" /></MapMessage>
  }
  if (vehicles.isError || summary.isError) {
    const error = vehicles.error ?? summary.error
    return <MapMessage><Typography color="error">{error instanceof Error ? error.message : 'Fleet data could not be loaded.'}</Typography></MapMessage>
  }
  if (!vehicles.data || !summary.data) {
    return <MapMessage><Typography color="error">Fleet data is incomplete.</Typography></MapMessage>
  }

  const selectedPosition = selectedId ? positions.get(selectedId) : undefined
  const select = (id: string) => { setSelectedId(id); setCameraLocked(true) }
  const liveLabel = liveState === 'connected' ? 'Live' : liveState === 'connecting' ? 'Connecting…' : 'Reconnecting…'
  const stats = [
    { label: 'Vehicles free', value: `${summary.data.vehiclesFree}/${summary.data.vehiclesTotal}` },
    { label: 'Drivers free', value: `${summary.data.driversFree}/${summary.data.driversTotal}` },
    { label: 'Rides live', value: String(summary.data.ridesInProgress) },
  ]

  return (
    <Box sx={{ height: '100%', minHeight: 560, display: 'grid', gridTemplateColumns: { xs: '1fr', md: '360px minmax(0, 1fr)' }, gap: 2, p: 2 }}>
      <Paper variant="outlined" sx={{ p: 2, overflow: 'auto', display: 'flex', flexDirection: 'column', minHeight: 0 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 1 }}>
          <Typography variant="h5" component="h1">Live map</Typography>
          <Box
            component="span"
            role="status"
            aria-label={`Live connection ${liveState}`}
            sx={{
              display: 'inline-flex', alignItems: 'center', gap: 0.75, height: 26, px: 1.25,
              borderRadius: `${radius.pill}px`, fontSize: '0.75rem', fontWeight: 600,
              bgcolor: liveState === 'connected' ? color.mintSoft : color.warningSoft,
              color: liveState === 'connected' ? color.mintInk : color.warning,
            }}
          >
            <Box component="span" aria-hidden sx={{
              width: 8, height: 8, borderRadius: '50%',
              bgcolor: liveState === 'connected' ? color.mintInk : color.warning,
              animation: liveState === 'connected' ? 'lt-pulse 2s infinite' : 'none',
            }} />
            {liveLabel}
          </Box>
        </Box>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 0.25, mb: 2 }}>Cluj-Napoca fleet, updated as trucks report</Typography>

        <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', border: `1px solid ${color.hairline}`, borderRadius: `${radius.md}px`, mb: 2.5 }}>
          {stats.map((stat, index) => (
            <Box key={stat.label} sx={{ px: 1.5, py: 1.25, borderLeft: index ? `1px solid ${color.hairline}` : 0 }}>
              <Typography sx={{ fontSize: '1.375rem', fontWeight: 700, lineHeight: 1.1 }}>{stat.value}</Typography>
              <Typography variant="caption" component="p" sx={{ mt: 0.25 }}>{stat.label}</Typography>
            </Box>
          ))}
        </Box>

        <Box sx={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', mb: 0.75 }}>
          <Typography variant="subtitle1" component="h2">Trucks</Typography>
          <Box sx={{ display: 'flex', gap: 1.5 }} aria-label="Legend">
            {(['free', 'busy', 'stale'] as const).map((state) => (
              <Box key={state} sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                <FleetSymbol state={state} size={10} title="" />
                <Typography variant="caption">{STATE_WORDS[state]}</Typography>
              </Box>
            ))}
          </Box>
        </Box>
        <List dense disablePadding sx={{ display: 'flex', flexDirection: 'column', gap: 0.5 }}>
          {rows.map((vehicle) => {
            const position = positions.get(vehicle.id)
            const stale = !position || position.stale
            const state = fleetStateOf(vehicle.free, stale)
            const ride = activeRides.get(vehicle.id)
            const driverName = ride ? driverNames.get(ride.driverId ?? '') : undefined
            return (
              <ListItemButton
                key={vehicle.id}
                selected={vehicle.id === selectedId}
                onClick={() => select(vehicle.id)}
                sx={{ gap: 1.5, py: 1, alignItems: 'flex-start' }}
              >
                <Box sx={{ pt: 0.5 }}><FleetSymbol state={state} /></Box>
                <Box sx={{ minWidth: 0, flex: 1 }}>
                  <Box sx={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', gap: 1 }}>
                    <Typography sx={{ fontWeight: 600, fontSize: '0.9375rem' }}>{vehicle.plate}</Typography>
                    <Typography variant="caption" sx={{ fontWeight: 600, color: state === 'free' ? color.blue700 : state === 'busy' ? color.ink : color.inkMuted }}>
                      {STATE_WORDS[state]}
                    </Typography>
                  </Box>
                  {ride ? (
                    <>
                      <Typography variant="caption" component="p" noWrap>
                        {[driverName, `${ride.origin.label} → ${ride.destination.label}`].filter(Boolean).join(' · ')}
                      </Typography>
                      <Box sx={{ mt: 0.75 }}>
                        <KmScale compact doneKm={position ? metresAlongRoute(ride.route, position) / 1000 : 0} totalKm={ride.distanceM / 1000} />
                      </Box>
                    </>
                  ) : (
                    <Typography variant="caption" component="p" noWrap>
                      {vehicle.model}{stale ? ' · no signal' : ''}
                    </Typography>
                  )}
                </Box>
              </ListItemButton>
            )
          })}
          {rows.length === 0 && <Typography color="text.secondary" sx={{ px: 1 }}>No vehicles yet. Add trucks under Vehicles.</Typography>}
        </List>
        {liveState !== 'connected' && <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>Live positions are reconnecting.</Typography>}
      </Paper>

      <Box sx={{ position: 'relative', minHeight: 420, borderRadius: `${radius.lg}px`, overflow: 'hidden', border: `1px solid ${color.hairline}` }}>
        <MapCanvas
          trucks={trucks}
          route={selectedRide?.route ?? []}
          selectedVehicleId={selectedId}
          cameraLocked={cameraLocked}
          onSelectTruck={select}
          onDragStart={() => setCameraLocked(false)}
          height="100%"
        />
        {selectedVehicle && (
          <Paper
            key={selectedVehicle.id}
            sx={{
              position: 'absolute', left: 16, top: 16, width: 'min(360px, calc(100% - 80px))', p: 2,
              border: `1px solid ${color.hairline}`, boxShadow: shadow.floating,
              animation: `lt-pop ${motion.base}ms ${motion.ease}`,
            }}
          >
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 1 }}>
              <Box sx={{ minWidth: 0 }}>
                <Typography variant="h6" component="h2">{selectedVehicle.plate}</Typography>
                <Typography variant="body2" color="text.secondary">{selectedVehicle.model}</Typography>
              </Box>
              {cameraLocked && (
                <Button size="small" variant="outlined" startIcon={<GpsNotFixedRoundedIcon />} onClick={() => setCameraLocked(false)}>Stop following</Button>
              )}
            </Box>
            {selectedRide ? (
              <Box sx={{ mt: 1.5, pt: 1.5, borderTop: `1px solid ${color.hairline}` }}>
                <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 1, mb: 0.5 }}>
                  <Typography sx={{ fontWeight: 600 }}>{selectedRide.origin.label} → {selectedRide.destination.label}</Typography>
                  <RideStatusChip status={selectedRide.status} />
                </Box>
                <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>Driver: {selectedDriver?.name ?? 'Unknown'}</Typography>
                <KmScale
                  doneKm={selectedPosition ? metresAlongRoute(selectedRide.route, selectedPosition) / 1000 : 0}
                  totalKm={selectedRide.distanceM / 1000}
                />
              </Box>
            ) : (
              <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5, pt: 1.5, borderTop: `1px solid ${color.hairline}` }}>No ride in progress.</Typography>
            )}
          </Paper>
        )}
      </Box>
    </Box>
  )
}

/** One word per legend state, used by the key and every row. */
const STATE_WORDS = { free: 'Free', busy: 'On a ride', stale: 'No signal' } as const

/** Titled placeholder shown while the fleet loads or when loading failed. */
function MapMessage({ children }: { children: ReactNode }) {
  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h5" component="h1" gutterBottom>Live map</Typography>
      <Box sx={{ display: 'flex', justifyContent: 'center', p: 2 }}>{children}</Box>
    </Box>
  )
}
