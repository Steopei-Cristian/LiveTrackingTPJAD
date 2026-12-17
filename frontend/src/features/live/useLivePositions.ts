import { useSyncExternalStore } from 'react'
import { getPositionSnapshot, subscribePositions } from './positionStore'

/**
 * Subscribes the component to the live position store and re-renders it on every change (including
 * stale flags flipping). Positions live outside the React Query cache so a GPS tick does not refetch
 * fleet data.
 *
 * @returns read-only map from vehicle id to its latest `LivePosition`.
 */
export function useLivePositions() {
  return useSyncExternalStore(subscribePositions, getPositionSnapshot, getPositionSnapshot)
}
