import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { clearSession, getSession } from '../auth/session'
import type { Role } from '../contracts/api'
import { NotificationBell } from '../features/notifications/NotificationBell'
import { paths } from './paths'

const links: Record<Role, { to: string; label: string }[]> = {
  DISPATCHER: [
    { to: paths.dashboard, label: 'Dashboard' },
    { to: paths.map, label: 'Map' },
    { to: paths.rides, label: 'Rides' },
    { to: paths.vehicles, label: 'Vehicles' },
    { to: paths.drivers, label: 'Drivers' },
  ],
  DRIVER: [
    { to: paths.driverRide, label: 'Current ride' },
    { to: paths.history, label: 'History' },
    { to: paths.driverDashboard, label: 'Dashboard' },
  ],
}

/** Top bar with the signed-in role's navigation; the page renders below it and fills the rest. */
export function AppLayout() {
  const navigate = useNavigate()
  const session = getSession()

  const logOut = () => {
    clearSession()
    navigate(paths.login, { replace: true })
  }

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <AppBar position="static">
        <Toolbar sx={{ gap: 1 }}>
          <Typography variant="h6" sx={{ mr: 2 }}>
            Live Tracking
          </Typography>
          {session &&
            links[session.role].map((link) => (
              <Button key={link.to} component={NavLink} to={link.to} color="inherit">
                {link.label}
              </Button>
            ))}
          <Box sx={{ flexGrow: 1 }} />
          {session?.role === 'DISPATCHER' && <NotificationBell />}
          <Button color="inherit" onClick={logOut}>
            Log out
          </Button>
        </Toolbar>
      </AppBar>
      <Box component="main" sx={{ flex: 1, minHeight: 0, overflow: 'auto' }}>
        <Outlet />
      </Box>
    </Box>
  )
}
