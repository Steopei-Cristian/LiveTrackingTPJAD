/**
 * Design tokens for the Road Atlas world: a cool map-paper ground, white sheets on 1px hairlines,
 * blue for actions and routes, mint only as a live/active accent. See DESIGN.md at the repo root.
 *
 * @module
 */

/**
 * Colour palette. Surfaces: `ground`, `paper`, `sunken`. Borders: `hairline`, `hairlineStrong`.
 * Text: `ink` (primary), `inkSecondary`, `inkMuted`. Blues (`blue*`) are for actions, planned routes
 * and selection. Mint is only the live/active accent. `success`, `warning` and `error` come with a
 * `*Soft` tint for backgrounds. `stale` marks a truck without a recent position.
 */
export const color = {
  /** Page background: cool map paper. */
  ground: '#F3F6F9',
  /** Surface of sheets, cards, dialogs and inputs. */
  paper: '#FFFFFF',
  /** Recessed areas: table headers, toggle tracks, empty chips. */
  sunken: '#EEF3F7',
  /** 1px borders and dividers. */
  hairline: '#D7E0E8',
  /** Borders that must stay visible: inputs, outlined buttons, scrollbars. */
  hairlineStrong: '#C2CFDB',
  /** Primary text and the strongest strokes. */
  ink: '#0E2233',
  /** Secondary text such as labels and nav links. */
  inkSecondary: '#4A5E70',
  /** Tertiary text: captions and placeholders. */
  inkMuted: '#5B6E80',
  /** Lightest blue: hover and selected backgrounds. */
  blue50: '#E8F1FA',
  /** Light blue: the primary palette's light tone. */
  blue100: '#D3E5F5',
  /** Selected-row outline. */
  blue200: '#B9D3EA',
  /** Primary blue: actions, planned routes, free trucks, focus ring. */
  blue: '#106EBE',
  /** Dark blue for text and links on light backgrounds. */
  blue700: '#0B5A9E',
  /** Darkest blue: info alert text. */
  blue800: '#0A4A82',
  /** Live/active accent only: the core of a truck on a ride, the live pulse. */
  mint: '#0FFCBE',
  /** Mint tint for backgrounds and text selection. */
  mintSoft: '#DCFEF3',
  /** Dark mint for text on `mintSoft`. */
  mintInk: '#04654C',
  /** Positive state: completed rides. */
  success: '#087A5B',
  /** Background tint for success. */
  successSoft: '#E0F5EE',
  /** Cautionary state: reconnecting. */
  warning: '#9A5205',
  /** Background tint for warnings. */
  warningSoft: '#FFF4E5',
  /** Errors and destructive actions. */
  error: '#B4232F',
  /** Background tint for errors. */
  errorSoft: '#FDECEE',
  /** A truck without a recent position. */
  stale: '#8B9BAA',
  /** The path a truck actually drove; planned routes stay blue. */
  driven: '#0A9A78',
} as const

/** Corner radii in pixels, from small controls (`sm`) to dialogs (`xl`); `pill` is fully rounded. */
export const radius = {
  /** Small items: menu entries, tooltips. */
  sm: 8,
  /** Inputs, buttons' containers, menus, alerts. */
  md: 12,
  /** Cards, sheets, popovers. */
  lg: 16,
  /** Dialogs. */
  xl: 20,
  /** Buttons, chips and badges: fully rounded. */
  pill: 999,
} as const

/** Animation durations in milliseconds (`fast`, `base`, `slow`) and the shared easing curve. */
export const motion = {
  /** Quick feedback. */
  fast: 150,
  /** Hover and focus transitions. */
  base: 200,
  /** Entrances and progress changes. */
  slow: 260,
  /** Exponential ease-out: quick start, soft landing. */
  ease: 'cubic-bezier(0.22, 1, 0.36, 1)',
} as const

/** Font stack of the whole UI: Barlow with system fallbacks. */
export const fontFamily = '"Barlow", system-ui, -apple-system, "Segoe UI", Roboto, sans-serif'

/** Chart series colours, in order: blue for ride counts, the driven teal for distance driven, then supporting hues. */
export const chartColors = [color.blue, color.driven, '#5B8FD6', '#7A8C9D'] as const

/** Elevation: `raised` for sheets and cards, `floating` for dialogs, menus and map overlays. */
export const shadow = {
  /** Sheets and cards resting on the ground. */
  raised: '0 1px 2px rgba(14, 34, 51, 0.06), 0 4px 12px rgba(14, 34, 51, 0.06)',
  /** Dialogs, menus and map overlays. */
  floating: '0 2px 6px rgba(14, 34, 51, 0.08), 0 12px 32px rgba(14, 34, 51, 0.12)',
} as const
