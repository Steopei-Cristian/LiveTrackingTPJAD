import type { PositionMessage } from '../../contracts/live'

export const STALE_AFTER_MS = 10_000

export interface LivePosition extends PositionMessage {
  receivedAt: number
  stale: boolean
}

type Listener = () => void

let snapshot: ReadonlyMap<string, LivePosition> = new Map()
const listeners = new Set<Listener>()
let staleTimer: ReturnType<typeof setInterval> | undefined

export function getPositionSnapshot(): ReadonlyMap<string, LivePosition> {
  return snapshot
}

export function subscribePositions(listener: Listener): () => void {
  listeners.add(listener)
  if (!staleTimer) staleTimer = setInterval(refreshStaleFlags, 1000)
  return () => {
    listeners.delete(listener)
    if (listeners.size === 0 && staleTimer) {
      clearInterval(staleTimer)
      staleTimer = undefined
    }
  }
}

export function updatePosition(value: unknown, receivedAt = Date.now()): boolean {
  if (!isPositionMessage(value)) return false
  const updated = new Map(snapshot)
  updated.set(value.vehicleId, { ...value, receivedAt, stale: false })
  snapshot = updated
  notify()
  return true
}

export function resetPositions(): void {
  snapshot = new Map()
  notify()
}

function refreshStaleFlags(): void {
  let changed = false
  const now = Date.now()
  const updated = new Map(snapshot)
  for (const [id, position] of updated) {
    const stale = now - position.receivedAt >= STALE_AFTER_MS
    if (stale !== position.stale) {
      updated.set(id, { ...position, stale })
      changed = true
    }
  }
  if (changed) {
    snapshot = updated
    notify()
  }
}

function notify(): void {
  listeners.forEach((listener) => listener())
}

export function isPositionMessage(value: unknown): value is PositionMessage {
  if (typeof value !== 'object' || value === null) return false
  const message = value as Record<string, unknown>
  return (
    typeof message.vehicleId === 'string' &&
    message.vehicleId.length > 0 &&
    (message.rideId === null || typeof message.rideId === 'string') &&
    typeof message.lat === 'number' &&
    Number.isFinite(message.lat) &&
    typeof message.lon === 'number' &&
    Number.isFinite(message.lon) &&
    typeof message.heading === 'number' &&
    Number.isFinite(message.heading) &&
    typeof message.speedKmh === 'number' &&
    Number.isFinite(message.speedKmh) &&
    typeof message.recordedAt === 'string'
  )
}
