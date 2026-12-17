import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import type { ReactNode } from 'react'

/** Props of {@link PageHeader}. */
interface PageHeaderProps {
  /** Page heading, rendered as the page's `h1`. */
  title: string
  /** One line of context under the title, such as a count or a scope. */
  subtitle?: ReactNode
  /** Primary actions, right-aligned. */
  actions?: ReactNode
}

/**
 * Page heading with an optional subtitle and a right-aligned action area.
 *
 * @param props - See `PageHeaderProps`.
 * @returns The header element.
 */
export function PageHeader({ title, subtitle, actions }: PageHeaderProps) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'flex-end', justifyContent: 'space-between', gap: 2, flexWrap: 'wrap', mb: 2.5 }}>
      <Box sx={{ minWidth: 0 }}>
        <Typography variant="h5" component="h1">
          {title}
        </Typography>
        {subtitle && (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
            {subtitle}
          </Typography>
        )}
      </Box>
      {actions && <Box sx={{ display: 'flex', gap: 1, alignItems: 'center', flexWrap: 'wrap' }}>{actions}</Box>}
    </Box>
  )
}

/**
 * Standard page frame: comfortable but dense padding, capped width on very wide screens.
 *
 * @param props - Component props.
 * @param props.children - The page content.
 * @returns The padded container.
 */
export function Page({ children }: { children: ReactNode }) {
  return <Box sx={{ px: { xs: 2, md: 3.5 }, py: { xs: 2, md: 3 }, maxWidth: 1440, mx: 'auto' }}>{children}</Box>
}
