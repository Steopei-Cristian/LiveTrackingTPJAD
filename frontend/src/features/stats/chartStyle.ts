import { color, fontFamily } from '../../theme/tokens'

/** Axis and grid styling shared by every stats chart: hairline grid, muted tabular labels. */
export const chartSx = {
  '& .MuiChartsAxis-line, & .MuiChartsAxis-tick': { stroke: color.hairlineStrong },
  '& .MuiChartsAxis-tickLabel': { fill: color.inkMuted, fontFamily, fontVariantNumeric: 'tabular-nums' },
  '& .MuiChartsGrid-line': { stroke: color.hairline, strokeDasharray: '3 4' },
  '& .MuiChartsAxis-left .MuiChartsAxis-line, & .MuiChartsAxis-left .MuiChartsAxis-tick': { display: 'none' },
} as const
