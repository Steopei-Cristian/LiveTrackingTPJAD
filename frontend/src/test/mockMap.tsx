// Stand-in for 'react-map-gl/mapbox' in tests. Use it in a test file with:
//   vi.mock('react-map-gl/mapbox', () => import('../../test/mockMap'))
// Clicking the map reports the point 46.78, 23.64.
import type { ReactNode } from 'react'

interface MockMapProps {
  onClick?: (event: { lngLat: { lat: number; lng: number } }) => void
  children?: ReactNode
}

export function Map({ onClick, children }: MockMapProps) {
  return (
    <div data-testid="map" onClick={() => onClick?.({ lngLat: { lat: 46.78, lng: 23.64 } })}>
      {children}
    </div>
  )
}

export function Marker({ children }: { children?: ReactNode }) {
  return <div data-testid="marker">{children}</div>
}

export default Map
