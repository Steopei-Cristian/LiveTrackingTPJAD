import { Navigate, Outlet } from 'react-router-dom'
import { getSession } from '../auth/session'
import type { Role } from '../contracts/api'
import { homeFor, paths } from './paths'

/** Renders the nested routes for one role. Anyone else is sent to the login page or their own home. */
export function RequireRole({ role }: { role: Role }) {
  const session = getSession()
  if (!session) return <Navigate to={paths.login} replace />
  if (session.role !== role) return <Navigate to={homeFor(session.role)} replace />
  return <Outlet />
}
