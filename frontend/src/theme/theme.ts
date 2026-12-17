import type {} from '@mui/x-date-pickers/themeAugmentation'
import { alpha, createTheme, type Shadows } from '@mui/material/styles'
import { color, fontFamily, motion, radius, shadow } from './tokens'

/** MUI's 25 elevation levels, mapped onto the two shadows of the design system. */
const shadows = [
  'none',
  shadow.raised,
  shadow.raised,
  shadow.raised,
  ...Array(21).fill(shadow.floating),
] as Shadows

/** Builds a CSS `transition` value for a comma-separated property list using the base duration and easing. */
const transition = (props: string) =>
  props
    .split(',')
    .map((prop) => `${prop.trim()} ${motion.base}ms ${motion.ease}`)
    .join(', ')

/**
 * The single MUI theme of the app: palette, shape, typography scale and per-component overrides,
 * all built from the tokens in `tokens.ts`. It also defines the global CSS (focus ring, selection
 * colour, scrollbars), the `lt-rise`, `lt-pop` and `lt-pulse` keyframes, and the
 * reduced-motion rule that turns animation off for users who ask for it.
 */
export const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: color.blue, dark: color.blue700, light: color.blue100, contrastText: '#FFFFFF' },
    secondary: { main: color.mint, dark: color.mintInk, light: color.mintSoft, contrastText: color.ink },
    success: { main: color.success, light: color.successSoft, contrastText: '#FFFFFF' },
    warning: { main: color.warning, light: color.warningSoft, contrastText: '#FFFFFF' },
    error: { main: color.error, light: color.errorSoft, contrastText: '#FFFFFF' },
    info: { main: color.blue, light: color.blue50, contrastText: '#FFFFFF' },
    text: { primary: color.ink, secondary: color.inkSecondary, disabled: '#9AA9B7' },
    background: { default: color.ground, paper: color.paper },
    divider: color.hairline,
    action: {
      hover: alpha(color.blue, 0.06),
      selected: color.blue50,
      selectedOpacity: 0.1,
      focus: alpha(color.blue, 0.12),
    },
  },
  shape: { borderRadius: radius.md },
  shadows,
  typography: {
    fontFamily,
    fontSize: 14,
    h1: { fontSize: '2rem', fontWeight: 700, letterSpacing: '-0.01em' },
    h2: { fontSize: '1.625rem', fontWeight: 700, letterSpacing: '-0.01em' },
    h3: { fontSize: '1.375rem', fontWeight: 700 },
    h4: { fontSize: '1.5rem', fontWeight: 700, letterSpacing: '-0.01em', lineHeight: 1.2 },
    h5: { fontSize: '1.5rem', fontWeight: 700, letterSpacing: '-0.01em', lineHeight: 1.2 },
    h6: { fontSize: '1.0625rem', fontWeight: 600, lineHeight: 1.3 },
    subtitle1: { fontSize: '1rem', fontWeight: 600, lineHeight: 1.35 },
    subtitle2: { fontSize: '0.875rem', fontWeight: 600 },
    body1: { fontSize: '0.9375rem', lineHeight: 1.5 },
    body2: { fontSize: '0.875rem', lineHeight: 1.45 },
    caption: { fontSize: '0.75rem', lineHeight: 1.4, color: color.inkMuted },
    overline: { fontSize: '0.6875rem', fontWeight: 600, letterSpacing: '0.08em', lineHeight: 1.5 },
    button: { textTransform: 'none', fontWeight: 600, letterSpacing: 0 },
  },
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        ':root': { colorScheme: 'light' },
        body: {
          backgroundColor: color.ground,
          fontVariantNumeric: 'tabular-nums',
          WebkitFontSmoothing: 'antialiased',
          MozOsxFontSmoothing: 'grayscale',
        },
        '::selection': { backgroundColor: color.mintSoft, color: color.ink },
        '*': { scrollbarWidth: 'thin', scrollbarColor: `${color.hairlineStrong} transparent` },
        ':focus-visible': { outline: `2px solid ${color.blue}`, outlineOffset: 2 },
        a: { color: color.blue700, textUnderlineOffset: '0.2em' },
        '@keyframes lt-rise': {
          from: { opacity: 0.4, transform: 'translateY(6px)' },
          to: { opacity: 1, transform: 'none' },
        },
        '@keyframes lt-pop': {
          from: { opacity: 0.4, transform: 'translateY(8px) scale(0.98)' },
          to: { opacity: 1, transform: 'none' },
        },
        '@keyframes lt-pulse': {
          '0%': { boxShadow: `0 0 0 0 ${alpha(color.mint, 0.7)}` },
          '70%': { boxShadow: `0 0 0 6px ${alpha(color.mint, 0)}` },
          '100%': { boxShadow: `0 0 0 0 ${alpha(color.mint, 0)}` },
        },
        '@media (prefers-reduced-motion: reduce)': {
          '*, *::before, *::after': {
            animationDuration: '0.01ms !important',
            animationIterationCount: '1 !important',
            transitionDuration: '0.01ms !important',
            scrollBehavior: 'auto !important',
          },
        },
      },
    },
    MuiAppBar: {
      defaultProps: { elevation: 0, color: 'inherit' },
      styleOverrides: {
        root: { backgroundColor: color.paper, color: color.ink, borderBottom: `1px solid ${color.hairline}` },
      },
    },
    MuiButtonBase: { defaultProps: { disableRipple: true } },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: {
        root: {
          borderRadius: radius.pill,
          paddingInline: 16,
          transition: transition('background-color, border-color, color, box-shadow, transform'),
          '&:active': { transform: 'scale(0.98)' },
        },
        sizeSmall: { paddingInline: 12, minHeight: 30 },
        sizeLarge: { paddingInline: 22, minHeight: 46, fontSize: '0.9375rem' },
        contained: { '&:hover': { boxShadow: `0 4px 12px ${alpha(color.blue, 0.28)}` } },
        outlined: {
          borderColor: color.hairlineStrong,
          backgroundColor: color.paper,
          '&:hover': { borderColor: color.blue, backgroundColor: color.blue50 },
        },
        text: { '&:hover': { backgroundColor: alpha(color.blue, 0.07) } },
      },
    },
    MuiIconButton: {
      styleOverrides: {
        root: {
          transition: transition('background-color, color, transform'),
          '&:hover': { backgroundColor: alpha(color.blue, 0.08) },
          '&:active': { transform: 'scale(0.94)' },
        },
      },
    },
    MuiPaper: {
      styleOverrides: {
        rounded: { borderRadius: radius.lg },
        outlined: { borderColor: color.hairline },
      },
    },
    MuiCard: {
      defaultProps: { variant: 'outlined' },
      styleOverrides: { root: { borderRadius: radius.lg, borderColor: color.hairline } },
    },
    MuiCardContent: {
      styleOverrides: { root: { padding: 20, '&:last-child': { paddingBottom: 20 } } },
    },
    MuiDialog: {
      styleOverrides: {
        paper: {
          borderRadius: radius.xl,
          boxShadow: shadow.floating,
          animation: `lt-pop ${motion.slow}ms ${motion.ease}`,
        },
      },
    },
    MuiBackdrop: {
      styleOverrides: { root: { '&:not(.MuiBackdrop-invisible)': { backgroundColor: alpha(color.ink, 0.36) } } },
    },
    MuiDialogTitle: {
      styleOverrides: { root: { fontSize: '1.25rem', fontWeight: 700, padding: '20px 24px 8px' } },
    },
    MuiDialogContent: { styleOverrides: { root: { padding: '8px 24px 16px' } } },
    MuiDialogActions: {
      styleOverrides: { root: { padding: '12px 24px 20px', gap: 8, '& > :not(style) ~ :not(style)': { marginLeft: 0 } } },
    },
    MuiPopover: {
      styleOverrides: {
        paper: { borderRadius: radius.lg, border: `1px solid ${color.hairline}`, boxShadow: shadow.floating },
      },
    },
    MuiMenu: {
      styleOverrides: { paper: { borderRadius: radius.md, marginTop: 4 }, list: { padding: 4 } },
    },
    MuiMenuItem: {
      styleOverrides: {
        root: {
          borderRadius: radius.sm,
          minHeight: 36,
          '&.Mui-selected': { backgroundColor: color.blue50, color: color.blue700, fontWeight: 600 },
        },
      },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          borderRadius: radius.md,
          backgroundColor: color.paper,
          transition: transition('box-shadow'),
          '& .MuiOutlinedInput-notchedOutline': { borderColor: color.hairlineStrong },
          '&:hover:not(.Mui-disabled, .Mui-error) .MuiOutlinedInput-notchedOutline': { borderColor: color.inkMuted },
          '&.Mui-focused': { boxShadow: `0 0 0 4px ${alpha(color.blue, 0.14)}` },
          '&.Mui-focused .MuiOutlinedInput-notchedOutline': { borderWidth: 1, borderColor: color.blue },
        },
      },
    },
    MuiPickersOutlinedInput: {
      styleOverrides: {
        root: {
          borderRadius: radius.md,
          backgroundColor: color.paper,
          '& .MuiPickersOutlinedInput-notchedOutline': { borderColor: color.hairlineStrong },
          '&.Mui-focused': { boxShadow: `0 0 0 4px ${alpha(color.blue, 0.14)}` },
          '&.Mui-focused .MuiPickersOutlinedInput-notchedOutline': { borderWidth: 1, borderColor: color.blue },
        },
      },
    },
    MuiInputLabel: { styleOverrides: { root: { '&.Mui-focused': { color: color.blue700 } } } },
    MuiChip: {
      styleOverrides: {
        root: { borderRadius: radius.pill, fontWeight: 600 },
        sizeSmall: { height: 24, fontSize: '0.75rem' },
        filled: { backgroundColor: color.sunken, color: color.inkSecondary },
        colorPrimary: { backgroundColor: color.blue50, color: color.blue700 },
        colorSuccess: { backgroundColor: color.successSoft, color: color.success },
        colorWarning: { backgroundColor: color.warningSoft, color: color.warning },
        colorError: { backgroundColor: color.errorSoft, color: color.error },
      },
    },
    MuiToggleButtonGroup: {
      styleOverrides: {
        root: {
          backgroundColor: color.sunken,
          borderRadius: radius.pill,
          padding: 3,
          gap: 2,
          border: `1px solid ${color.hairline}`,
        },
        grouped: {
          border: 0,
          borderRadius: `${radius.pill}px !important`,
          margin: 0,
          '&.Mui-selected, &.Mui-selected:hover': {
            backgroundColor: color.paper,
            color: color.blue700,
            boxShadow: shadow.raised,
          },
        },
      },
    },
    MuiToggleButton: {
      styleOverrides: {
        root: {
          textTransform: 'none',
          fontWeight: 600,
          color: color.inkSecondary,
          paddingInline: 14,
          transition: transition('background-color, color, box-shadow'),
          '&:hover': { backgroundColor: alpha(color.blue, 0.06) },
        },
        sizeSmall: { paddingBlock: 4 },
      },
    },
    MuiTable: { styleOverrides: { root: { fontVariantNumeric: 'tabular-nums' } } },
    MuiTableCell: {
      styleOverrides: {
        root: { borderColor: color.hairline, paddingBlock: 10 },
        sizeSmall: { paddingBlock: 8 },
        head: {
          backgroundColor: color.sunken,
          color: color.inkSecondary,
          fontSize: '0.75rem',
          fontWeight: 600,
          letterSpacing: '0.04em',
          textTransform: 'uppercase',
          whiteSpace: 'nowrap',
        },
      },
    },
    MuiTableRow: {
      styleOverrides: {
        root: {
          transition: transition('background-color'),
          '&:last-child td': { borderBottom: 0 },
          '&.MuiTableRow-hover:hover': { backgroundColor: color.blue50 },
          '&.Mui-selected, &.Mui-selected:hover': { backgroundColor: color.blue50 },
        },
      },
    },
    MuiListItemButton: {
      styleOverrides: {
        root: {
          borderRadius: radius.md,
          transition: transition('background-color, box-shadow'),
          '&.Mui-selected': { backgroundColor: color.blue50, boxShadow: `inset 0 0 0 1px ${color.blue200}` },
          '&.Mui-selected:hover': { backgroundColor: color.blue50 },
        },
      },
    },
    MuiAlert: {
      styleOverrides: {
        root: {
          borderRadius: radius.md,
          alignItems: 'center',
          fontWeight: 500,
          variants: [
            { props: { variant: 'standard', severity: 'info' }, style: { backgroundColor: color.blue50, color: color.blue800 } },
            { props: { variant: 'standard', severity: 'success' }, style: { backgroundColor: color.successSoft, color: color.success } },
            { props: { variant: 'standard', severity: 'warning' }, style: { backgroundColor: color.warningSoft, color: color.warning } },
            { props: { variant: 'standard', severity: 'error' }, style: { backgroundColor: color.errorSoft, color: color.error } },
          ],
        },
      },
    },
    MuiBadge: {
      styleOverrides: { badge: { fontWeight: 700, fontSize: '0.6875rem', minWidth: 18, height: 18, padding: '0 5px' } },
    },
    MuiTooltip: {
      styleOverrides: { tooltip: { backgroundColor: color.ink, borderRadius: radius.sm, fontSize: '0.75rem' } },
    },
    MuiCircularProgress: { defaultProps: { size: 28, thickness: 4.5 } },
    MuiLinearProgress: { styleOverrides: { root: { borderRadius: radius.pill, backgroundColor: color.sunken } } },
    MuiDivider: { styleOverrides: { root: { borderColor: color.hairline } } },
    MuiStepIcon: {
      styleOverrides: {
        root: {
          color: color.hairlineStrong,
          '&.Mui-active': { color: color.blue },
          '&.Mui-completed': { color: color.blue700 },
        },
        text: { fontWeight: 700, fontFamily },
      },
    },
    MuiStepLabel: {
      styleOverrides: {
        label: { fontWeight: 600, color: color.inkMuted, '&.Mui-active, &.Mui-completed': { color: color.ink, fontWeight: 600 } },
      },
    },
    MuiStepConnector: { styleOverrides: { line: { borderColor: color.hairline } } },
    MuiAutocomplete: {
      styleOverrides: { paper: { borderRadius: radius.md, boxShadow: shadow.floating, border: `1px solid ${color.hairline}` } },
    },
  },
})
