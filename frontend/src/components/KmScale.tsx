import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { color, motion, radius } from '../theme/tokens'

/** Distance progress drawn like an atlas scale bar: driven in blue, the rest in hairline grey. */
export function KmScale({ doneKm, totalKm }: { doneKm: number; totalKm: number }) {
  const share = totalKm > 0 ? Math.min(1, Math.max(0, doneKm / totalKm)) : 0
  return (
    <Box>
      <Box
        role="progressbar"
        aria-label="Distance driven"
        aria-valuemin={0}
        aria-valuemax={Math.round(totalKm * 10) / 10}
        aria-valuenow={Math.round(doneKm * 10) / 10}
        sx={{ height: 8, borderRadius: `${radius.pill}px`, bgcolor: color.sunken, overflow: 'hidden', boxShadow: `inset 0 0 0 1px ${color.hairline}` }}
      >
        <Box sx={{ height: '100%', width: `${share * 100}%`, bgcolor: color.blue, borderRadius: `${radius.pill}px`, transition: `width ${motion.slow}ms ${motion.ease}` }} />
      </Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 0.75 }}>
        <Typography variant="caption">{doneKm.toFixed(1)} km driven</Typography>
        <Typography variant="caption">{Math.max(0, totalKm - doneKm).toFixed(1)} km left</Typography>
      </Box>
    </Box>
  )
}
