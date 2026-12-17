import Box from '@mui/material/Box'
import type { ReactNode } from 'react'
import { color, radius } from '../theme/tokens'

/** A white sheet on a hairline that holds a table; scrolls sideways on narrow screens. */
export function TableSheet({ children }: { children: ReactNode }) {
  return (
    <Box
      sx={{
        bgcolor: color.paper,
        border: `1px solid ${color.hairline}`,
        borderRadius: `${radius.lg}px`,
        overflowX: 'auto',
        '& > table': { minWidth: 720 },
        '& thead th:first-of-type': { pl: 2.5 },
        '& tbody td:first-of-type': { pl: 2.5 },
        '& thead th:last-of-type, & tbody td:last-of-type': { pr: 2 },
      }}
    >
      {children}
    </Box>
  )
}

/** Free/busy cell: the legend symbol next to the words, so state never relies on colour alone. */
export function AvailabilityCell({ free, children }: { free: boolean; children: ReactNode }) {
  return (
    <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 1, color: free ? color.blue700 : color.inkSecondary, fontWeight: 600 }}>
      <Box component="span" aria-hidden sx={{ width: 10, height: 10, borderRadius: '50%', ...(free ? { border: `2px solid ${color.blue}` } : { background: `radial-gradient(circle, ${color.mint} 0 34%, ${color.blue} 36%)` }) }} />
      {children}
    </Box>
  )
}

/** An empty table body: what is missing, and how to fill it. */
export function EmptyRow({ colSpan, title, hint }: { colSpan: number; title: string; hint: string }) {
  return (
    <tr>
      <Box component="td" colSpan={colSpan} sx={{ py: 5, px: 2, textAlign: 'center' }}>
        <Box sx={{ fontWeight: 600, color: color.ink }}>{title}</Box>
        <Box sx={{ mt: 0.5, fontSize: '0.875rem', color: color.inkSecondary }}>{hint}</Box>
      </Box>
    </tr>
  )
}
