import { afterEach, describe, expect, it, vi } from 'vitest'
import { getPositionSnapshot, resetPositions, STALE_AFTER_MS, subscribePositions, updatePosition } from './positionStore'

const position = (vehicleId: string, extra: Record<string, unknown> = {}) => ({
  vehicleId,
  rideId: null,
  lat: 46.77,
  lon: 23.62,
  heading: 90,
  speedKmh: 0,
  recordedAt: '2026-12-13T10:00:00Z',
  ...extra,
})

afterEach(() => {
  resetPositions()
  vi.useRealTimers()
})

describe('live position store', () => {
  it('updates positions by vehicle and preserves other vehicles', () => {
    updatePosition(position('v1'), 1000)
    updatePosition(position('v2'), 2000)
    updatePosition(position('v1', { lat: 46.8 }), 3000)

    expect(getPositionSnapshot().size).toBe(2)
    expect(getPositionSnapshot().get('v1')).toMatchObject({ lat: 46.8, receivedAt: 3000, stale: false })
    expect(getPositionSnapshot().get('v2')?.lat).toBe(46.77)
  })

  it('ignores malformed payloads', () => {
    expect(updatePosition({ vehicleId: 'bad', lat: Number.NaN })).toBe(false)
    expect(getPositionSnapshot().size).toBe(0)
  })

  it('marks a truck stale after ten seconds and notifies subscribers', () => {
    vi.useFakeTimers()
    vi.setSystemTime(1000)
    const listener = vi.fn()
    const unsubscribe = subscribePositions(listener)
    updatePosition(position('v1'), 1000)
    expect(getPositionSnapshot().get('v1')?.stale).toBe(false)

    vi.advanceTimersByTime(STALE_AFTER_MS)

    expect(getPositionSnapshot().get('v1')?.stale).toBe(true)
    expect(listener).toHaveBeenCalled()
    unsubscribe()
  })
})
