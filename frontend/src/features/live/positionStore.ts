import type { PositionMessage } from '../../contracts/live'

/**
 * Age, in milliseconds, after which a truck's last position is flagged stale (10 s without a new
 * STOMP message). The map then shows the truck as having no live signal.
 */
export const STALE_AFTER_MS = 10_000

/**
 * Latest known position of one truck, as held in the live store. It is a {@link PositionMessage}
 * as sent on the broker (`vehicleId`, `rideId`, `lat`, `lon`, `heading`, `speedKmh`, `recordedAt`)
 * plus two client-side fields. `vehicleId` identifies the truck, `lat`/`lon` are WGS84 degrees,
 * `speedKmh` is the speed in km/h and `recordedAt` is the GPS timestamp (ISO-8601) set by the
 * simulator, not by the browser.
 */
export interface LivePosition extends PositionMessage {
  /** Browser clock time (epoch ms) at which this message arrived; the stale rule uses it, not `recordedAt`. */
  receivedAt: number
  /** True once more than {@link STALE_AFTER_MS} has elapsed since `receivedAt`. */
  stale: boolean
}

type Listener = () => void

// Module-level store: one immutable snapshot, replaced on every change so useSyncExternalStore sees a new reference.
let snapshot: ReadonlyMap<string, LivePosition> = new Map()
const listeners = new Set<Listener>()
let staleTimer: ReturnType<typeof setInterval> | undefined

/**
 * Returns the current immutable snapshot of live positions, keyed by `vehicleId`. The same Map
 * instance is returned until a position changes, as `useSyncExternalStore` requires.
 *
 * @returns read-only map from vehicle id to its latest position.
 */
export function getPositionSnapshot(): ReadonlyMap<string, LivePosition> {
  return snapshot
}

/**
 * Registers a change listener for the store. The first listener starts a 1 s timer that re-evaluates
 * the stale flags; the timer stops again when the last listener unsubscribes.
 *
 * @param listener callback invoked, without arguments, after every snapshot change.
 * @returns an unsubscribe function.
 */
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

/**
 * Validates a decoded broker payload and stores it as the latest position of its vehicle, marked
 * fresh (`stale: false`). Invalid payloads are dropped and leave the store untouched.
 *
 * @param value decoded STOMP message body; anything that fails {@link isPositionMessage} is ignored.
 * @param receivedAt arrival time in epoch ms; defaults to now, injectable for tests.
 * @returns true when the payload was valid and stored, false when it was rejected.
 */
export function updatePosition(value: unknown, receivedAt = Date.now()): boolean {
  if (!isPositionMessage(value)) return false
  const updated = new Map(snapshot)
  updated.set(value.vehicleId, { ...value, receivedAt, stale: false })
  snapshot = updated
  notify()
  return true
}

/** Clears every stored position, for example when the user logs out, and notifies listeners. */
export function resetPositions(): void {
  snapshot = new Map()
  notify()
}

// Timer tick: flips `stale` on positions older than STALE_AFTER_MS and notifies only if something changed.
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

// Calls every registered listener.
function notify(): void {
  listeners.forEach((listener) => listener())
}

/**
 * Type guard for the `/topic/positions` payload shape: string `vehicleId`, `rideId` that is a string
 * or null, finite numeric `lat`, `lon`, `heading` and `speedKmh`, and a string `recordedAt`.
 *
 * @param value any decoded JSON value.
 * @returns true when `value` is a well-formed {@link PositionMessage}.
 */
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
