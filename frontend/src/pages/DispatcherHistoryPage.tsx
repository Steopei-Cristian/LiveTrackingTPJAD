import { useMemo } from 'react'
import type { RideResponse } from '../contracts/api'
import { useDrivers } from '../features/drivers/driversApi'
import { RideHistory } from '../features/history/RideHistory'
import { useRides } from '../features/rides/ridesApi'
import { useVehicles } from '../features/vehicles/vehiclesApi'

/** Every completed ride in the fleet, newest first, with its truck and driver. */
export function DispatcherHistoryPage() {
  const rides = useRides('COMPLETED')
  const vehicles = useVehicles()
  const drivers = useDrivers()

  const sorted = useMemo(
    () => [...(rides.data ?? [])].sort((a, b) => finishedAt(b) - finishedAt(a)),
    [rides.data],
  )
  const plates = useMemo(() => new Map((vehicles.data ?? []).map((v) => [v.id, v.plate])), [vehicles.data])
  const names = useMemo(() => new Map((drivers.data ?? []).map((d) => [d.id, d.name])), [drivers.data])

  const describe = (ride: RideResponse) => {
    const parts = [
      ride.vehicleId ? plates.get(ride.vehicleId) : undefined,
      ride.driverId ? names.get(ride.driverId) : undefined,
    ].filter(Boolean)
    return parts.length > 0 ? parts.join(' · ') : undefined
  }

  return <RideHistory rides={sorted} loading={rides.isLoading} error={rides.error} describe={describe} />
}

function finishedAt(ride: RideResponse): number {
  return new Date(ride.completedAt ?? ride.createdAt).getTime()
}
