import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { color } from '../theme/tokens'

/**
 * Map key for the teal line: the path that was actually driven, as opposed to the blue planned route.
 *
 * @returns The key element.
 */
export function DrivenPathKey() {
  return (
    <Box sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.75 }}>
      <Box aria-hidden sx={{ width: 18, height: 4, borderRadius: '2px', bgcolor: color.driven }} />
      <Typography variant="caption">Driven path</Typography>
    </Box>
  )
}
