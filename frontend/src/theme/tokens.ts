/**
 * Design tokens for the Road Atlas world: a cool map-paper ground, white sheets on 1px hairlines,
 * blue for actions and routes, mint only as a live/active accent. See DESIGN.md at the repo root.
 */
export const color = {
  ground: '#F3F6F9',
  paper: '#FFFFFF',
  sunken: '#EEF3F7',
  hairline: '#D7E0E8',
  hairlineStrong: '#C2CFDB',
  ink: '#0E2233',
  inkSecondary: '#4A5E70',
  inkMuted: '#5B6E80',
  blue50: '#E8F1FA',
  blue100: '#D3E5F5',
  blue200: '#B9D3EA',
  blue: '#106EBE',
  blue700: '#0B5A9E',
  blue800: '#0A4A82',
  mint: '#0FFCBE',
  mintSoft: '#DCFEF3',
  mintInk: '#04654C',
  success: '#087A5B',
  successSoft: '#E0F5EE',
  warning: '#9A5205',
  warningSoft: '#FFF4E5',
  error: '#B4232F',
  errorSoft: '#FDECEE',
  stale: '#8B9BAA',
  /** The path a truck actually drove; planned routes stay blue. */
  driven: '#0A9A78',
} as const

export const radius = {
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  pill: 999,
} as const

export const motion = {
  fast: 150,
  base: 200,
  slow: 260,
  /** Exponential ease-out: quick start, soft landing. */
  ease: 'cubic-bezier(0.22, 1, 0.36, 1)',
} as const

export const fontFamily = '"Barlow", system-ui, -apple-system, "Segoe UI", Roboto, sans-serif'

/** Chart series colours, in order: blue for ride counts, the driven teal for distance driven, then supporting hues. */
export const chartColors = [color.blue, color.driven, '#5B8FD6', '#7A8C9D'] as const

export const shadow = {
  raised: '0 1px 2px rgba(14, 34, 51, 0.06), 0 4px 12px rgba(14, 34, 51, 0.06)',
  floating: '0 2px 6px rgba(14, 34, 51, 0.08), 0 12px 32px rgba(14, 34, 51, 0.12)',
} as const
