import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { color, motion } from '../theme/tokens'

/** Props of {@link KmScale}. */
interface KmScaleProps {
  /** Distance driven so far in kilometres; clamped to the scale. */
  doneKm: number
  /** Planned length of the ride in kilometres; the full width of the scale. */
  totalKm: number
  /** A slim bar with no labels, for list rows. */
  compact?: boolean
}

/** Pick a segment length so the bar shows 3–6 segments, like the scale on an atlas sheet. */
function segmentKm(totalKm: number): number {
  const steps = [0.25, 0.5, 1, 2, 5, 10, 20, 25, 50, 100]
  return steps.find((step) => totalKm / step <= 6) ?? 100
}

/** Formats a tick label: whole numbers as is, otherwise one decimal (two below 1 km). */
const formatKm = (km: number) => (Number.isInteger(km) ? String(km) : km.toFixed(km < 1 ? 2 : 1))

/**
 * Distance progress drawn as an atlas scale bar: a hairline-framed bar of alternating ink and paper
 * kilometre segments, with the driven part laid over it in blue.
 *
 * @param props - See `KmScaleProps`.
 * @returns The scale element, exposed to assistive technology as a progress bar.
 */
export function KmScale({ doneKm, totalKm, compact = false }: KmScaleProps) {
  const share = totalKm > 0 ? Math.min(1, Math.max(0, doneKm / totalKm)) : 0
  const step = segmentKm(totalKm)
  const segmentShare = totalKm > 0 ? Math.min(1, step / totalKm) : 1
  const ticks: number[] = []
  for (let km = 0; km < totalKm - step * 0.35; km += step) ticks.push(km)
  const height = compact ? 6 : 10

  return (
    <Box>
      <Box
        role="progressbar"
        aria-label="Distance driven"
        aria-valuemin={0}
        aria-valuemax={Math.round(totalKm * 10) / 10}
        aria-valuenow={Math.round(doneKm * 10) / 10}
        aria-valuetext={`${doneKm.toFixed(1)} of ${totalKm.toFixed(1)} km`}
        sx={{
          position: 'relative',
          height,
          border: `1px solid ${color.ink}`,
          borderRadius: '2px',
          overflow: 'hidden',
          background: `repeating-linear-gradient(90deg, ${color.ink} 0 ${segmentShare * 50}%, ${color.paper} ${segmentShare * 50}% ${segmentShare * 100}%)`,
        }}
      >
        <Box
          sx={{
            position: 'absolute',
            inset: 0,
            width: `${share * 100}%`,
            bgcolor: color.blue,
            boxShadow: share > 0 && share < 1 ? `2px 0 0 ${color.mint}` : 'none',
            transition: `width ${motion.slow}ms ${motion.ease}`,
          }}
        />
      </Box>
      {!compact && (
        <>
          <Box sx={{ position: 'relative', height: 16, mt: 0.25 }} aria-hidden>
            {ticks.map((km) => (
              <Typography
                key={km}
                variant="caption"
                sx={{ position: 'absolute', left: `${(km / totalKm) * 100}%`, transform: km === 0 ? 'none' : 'translateX(-50%)', fontSize: '0.75rem' }}
              >
                {formatKm(km)}
              </Typography>
            ))}
            <Typography variant="caption" sx={{ position: 'absolute', right: 0, fontSize: '0.75rem', fontWeight: 600, color: color.ink }}>
              {totalKm.toFixed(1)} km
            </Typography>
          </Box>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 0.5 }}>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>{doneKm.toFixed(1)} km driven</Typography>
            <Typography variant="body2" color="text.secondary">{Math.max(0, totalKm - doneKm).toFixed(1)} km left</Typography>
          </Box>
        </>
      )}
    </Box>
  )
}
