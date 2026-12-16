import { Navigate, Route, Routes } from 'react-router-dom'
import { getSession } from '../auth/session'
import { DashboardPage } from '../pages/DashboardPage'
import { DriverDashboardPage } from '../pages/DriverDashboardPage'
import { DriverRidePage } from '../pages/DriverRidePage'
import { DriversPage } from '../pages/DriversPage'
import { HistoryPage } from '../pages/HistoryPage'
import { LoginPage } from '../pages/LoginPage'
import { MapPage } from '../pages/MapPage'
import { RidesPage } from '../pages/RidesPage'
import { VehiclesPage } from '../pages/VehiclesPage'
import { AppLayout } from './AppLayout'
import { RequireRole } from './RequireRole'
import { homeFor, paths } from './paths'

function Fallback() {
  const session = getSession()
  return <Navigate to={session ? homeFor(session.role) : paths.login} replace />
}

/** Every route of the app. Pages are replaced in place by the track that owns them. */
export function AppRouter() {
  return (
    <Routes>
      <Route path={paths.login} element={<LoginPage />} />
      <Route element={<AppLayout />}>
        <Route element={<RequireRole role="DISPATCHER" />}>
          <Route path={paths.dashboard} element={<DashboardPage />} />
          <Route path={paths.map} element={<MapPage />} />
          <Route path={paths.rides} element={<RidesPage />} />
          <Route path={paths.vehicles} element={<VehiclesPage />} />
          <Route path={paths.drivers} element={<DriversPage />} />
        </Route>
        <Route element={<RequireRole role="DRIVER" />}>
          <Route path={paths.driverRide} element={<DriverRidePage />} />
          <Route path={paths.history} element={<HistoryPage />} />
          <Route path={paths.driverDashboard} element={<DriverDashboardPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Fallback />} />
    </Routes>
  )
}
