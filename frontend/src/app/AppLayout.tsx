import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { clearSession, getSession } from '../auth/session'
import { FleetSymbol } from '../components/FleetSymbol'
import type { Role } from '../contracts/api'
import { NotificationBell } from '../features/notifications/NotificationBell'
import { color, motion, radius } from '../theme/tokens'
import { paths } from './paths'

/** Navigation entries per role, in display order. */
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

/** Human-readable role names for the badge in the top bar. */
const ROLE_LABELS: Record<Role, string> = { DISPATCHER: 'Dispatcher', DRIVER: 'Driver' }

/** Style shared by the nav buttons; `.active` marks the current route (set by NavLink). */
const navLinkSx = {
  px: 1.75,
  height: 36,
  color: color.inkSecondary,
  fontWeight: 600,
  whiteSpace: 'nowrap',
  '&:hover': { color: color.ink, backgroundColor: color.sunken },
  '&.active': { color: color.blue700, backgroundColor: color.blue50 },
}

/**
 * Layout route: a top bar with the signed-in role's navigation, a role badge, the notification bell
 * (dispatchers only) and a log-out button. The matched page renders below it through `<Outlet />`
 * and fills the remaining height. Log out clears the stored token and returns to the login page.
 *
 * @returns The app shell element.
 */
export function AppLayout() {
  const navigate = useNavigate()
  const location = useLocation()
  const session = getSession()

  const logOut = () => {
    clearSession()
    navigate(paths.login, { replace: true })
  }

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <AppBar position="static">
        <Toolbar sx={{ gap: 0.5, minHeight: { xs: 60 }, px: { xs: 2, md: 3 } }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.25, mr: { xs: 1, md: 3 } }}>
            <FleetSymbol state="busy" size={18} title="" />
            <Typography component="span" sx={{ display: { xs: 'none', sm: 'inline' }, fontWeight: 700, fontSize: '1.0625rem', letterSpacing: '-0.01em', whiteSpace: 'nowrap' }}>
              Live Tracking
            </Typography>
          </Box>
          <Box
            component="nav"
            aria-label="Main"
            sx={{
              display: 'flex',
              gap: 0.5,
              overflowX: 'auto',
              minWidth: 0,
              scrollbarWidth: 'none',
              // On phones the nav scrolls; fade the cut edge so it reads as more, not as clipped.
              maskImage: { xs: 'linear-gradient(to right, #000 80%, transparent)', sm: 'none' },
            }}
          >
            {session &&
              links[session.role].map((link) => (
                <Button key={link.to} component={NavLink} to={link.to} sx={navLinkSx}>
                  {link.label}
                </Button>
              ))}
          </Box>
          <Box sx={{ flexGrow: 1 }} />
          {session && (
            <Typography
              component="span"
              sx={{
                display: { xs: 'none', md: 'inline-flex' },
                px: 1.25,
                height: 26,
                alignItems: 'center',
                borderRadius: `${radius.pill}px`,
                border: `1px solid ${color.hairline}`,
                color: color.inkSecondary,
                fontSize: '0.75rem',
                fontWeight: 600,
                mr: 0.5,
              }}
            >
              {ROLE_LABELS[session.role]}
            </Typography>
          )}
          {session?.role === 'DISPATCHER' && <NotificationBell />}
          <Button
            onClick={logOut}
            aria-label="Log out"
            startIcon={<LogoutRoundedIcon />}
            sx={{ color: color.inkSecondary, ml: 0.5, minWidth: 0, whiteSpace: 'nowrap', '& .MuiButton-startIcon': { mr: { xs: 0, sm: 1 } } }}
          >
            <Box component="span" sx={{ display: { xs: 'none', sm: 'inline' } }}>Log out</Box>
          </Button>
        </Toolbar>
      </AppBar>
      <Box
        component="main"
        key={location.pathname}
        sx={{ flex: 1, minHeight: 0, overflow: 'auto', animation: `lt-rise ${motion.slow}ms ${motion.ease}` }}
      >
        <Outlet />
      </Box>
    </Box>
  )
}
