import { color, fontFamily } from '../../theme/tokens'

/** Axis and grid styling shared by every stats chart: hairline grid, muted tabular labels. */
export const chartSx = {
  /** Axis lines and tick marks in the stronger hairline colour. */
  '& .MuiChartsAxis-line, & .MuiChartsAxis-tick': {
    /** Line colour. */
    stroke: color.hairlineStrong,
  },
  /** Tick labels: muted ink, the app font, tabular digits so numbers align. */
  '& .MuiChartsAxis-tickLabel': {
    /** Text colour. */
    fill: color.inkMuted,
    /** App font family. */
    fontFamily,
    /** Fixed-width digits. */
    fontVariantNumeric: 'tabular-nums',
  },
  /** Horizontal grid lines: faint and dashed. */
  '& .MuiChartsGrid-line': {
    /** Line colour. */
    stroke: color.hairline,
    /** 3 px dash, 4 px gap. */
    strokeDasharray: '3 4',
  },
  /** The left axis line and ticks are hidden; the grid carries the scale. */
  '& .MuiChartsAxis-left .MuiChartsAxis-line, & .MuiChartsAxis-left .MuiChartsAxis-tick': {
    /** Hides the element. */
    display: 'none',
  },
} as const
