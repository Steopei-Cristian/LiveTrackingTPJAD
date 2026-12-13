import { useSyncExternalStore } from 'react'
import { getPositionSnapshot, subscribePositions } from './positionStore'

/** Live positions are kept outside the query cache so a GPS tick does not refetch fleet data. */
export function useLivePositions() {
  return useSyncExternalStore(subscribePositions, getPositionSnapshot, getPositionSnapshot)
}
