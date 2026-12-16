import { RideHistory } from '../features/history/RideHistory'
import { useRideHistory } from '../features/history/historyApi'

/** The signed-in driver's completed rides. */
export function HistoryPage() {
  const history = useRideHistory()
  return <RideHistory rides={history.data ?? []} loading={history.isLoading} error={history.error} />
}
