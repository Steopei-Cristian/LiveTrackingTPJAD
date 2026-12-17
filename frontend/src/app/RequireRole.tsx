import { Navigate, Outlet } from 'react-router-dom'
import { getSession } from '../auth/session'
import type { Role } from '../contracts/api'
import { homeFor, paths } from './paths'

/**
 * Route guard that renders the nested routes for one role. A signed-out visitor is sent to the login
 * page and a user with the other role to their own home page.
 *
 * @param props - Component props.
 * @param props.role - The only role allowed to see the nested routes.
 * @returns The nested routes, or a redirect.
 */
export function RequireRole({ role }: { role: Role }) {
  const session = getSession()
  if (!session) return <Navigate to={paths.login} replace />
  if (session.role !== role) return <Navigate to={homeFor(session.role)} replace />
  return <Outlet />
}
