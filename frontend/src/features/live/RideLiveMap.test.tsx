import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { RideResponse } from '../../contracts/api'
import type { MapCanvasProps } from '../map/MapCanvas'
import { RideLiveMap } from './RideLiveMap'

let lastProps: MapCanvasProps = {}
vi.mock('../map/MapCanvas', () => ({
  MapCanvas: (props: MapCanvasProps) => {
    lastProps = props
    return <div data-testid="map" onMouseDown={() => props.onDragStart?.()} />
  },
}))
vi.mock('./useLiveConnection', () => ({ useLiveConnection: () => 'connected' }))
vi.mock('./useLivePositions', () => ({ useLivePositions: () => new Map() }))

const ride: RideResponse = {
  id: 'r1',
  origin: { lat: 46.77, lon: 23.62, label: 'Depot' },
  destination: { lat: 46.78, lon: 23.64, label: 'Hub' },
  route: [{ lat: 46.77, lon: 23.62 }, { lat: 46.78, lon: 23.64 }],
  distanceM: 2100,
  durationS: 300,
  status: 'IN_PROGRESS',
  vehicleId: 'v1',
  driverId: 'd1',
  createdAt: '2026-12-13T10:00:00Z',
  startedAt: '2026-12-13T10:05:00Z',
  completedAt: null,
}

describe('RideLiveMap camera lock', () => {
  it('follows the truck of a ride in progress until the driver unlocks it', async () => {
    const user = userEvent.setup({ delay: null })
    render(<RideLiveMap ride={ride} />)

    expect(lastProps).toMatchObject({ selectedVehicleId: 'v1', cameraLocked: true })
    await user.click(screen.getByRole('button', { name: 'Stop following' }))
    expect(lastProps.cameraLocked).toBe(false)

    await user.click(screen.getByRole('button', { name: 'Follow truck' }))
    expect(lastProps.cameraLocked).toBe(true)
  })

  it('unlocks when the map is dragged and locks again when the truck is clicked', async () => {
    const user = userEvent.setup({ delay: null })
    render(<RideLiveMap ride={ride} />)

    await user.pointer({ keys: '[MouseLeft>]', target: screen.getByTestId('map') })
    expect(lastProps.cameraLocked).toBe(false)

    lastProps.onSelectTruck?.('v1')
    expect(await screen.findByRole('button', { name: 'Stop following' })).toBeInTheDocument()
  })

  it('offers no lock before the ride starts', () => {
    render(<RideLiveMap ride={{ ...ride, status: 'PLANNED', startedAt: null }} />)
    expect(lastProps.cameraLocked).toBe(false)
    expect(screen.queryByRole('button', { name: 'Stop following' })).not.toBeInTheDocument()
  })
})
