import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { MapCanvas } from './MapCanvas'

describe('MapCanvas', () => {
  it('shows a useful empty state when no Mapbox token is configured', () => {
    render(<MapCanvas route={[{ lat: 46.7, lon: 23.6 }, { lat: 46.8, lon: 23.7 }]} />)

    expect(screen.getByText(/Add a Mapbox public token/)).toBeInTheDocument()
  })
})
