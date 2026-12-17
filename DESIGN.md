---
name: Live Tracking
description: Fleet tracking for a Cluj-Napoca dispatcher and their drivers, drawn as a road atlas legend.
colors:
  ground: "#F3F6F9"
  paper: "#FFFFFF"
  sunken: "#EEF3F7"
  hairline: "#D7E0E8"
  hairline-strong: "#C2CFDB"
  ink: "#0E2233"
  ink-secondary: "#4A5E70"
  ink-muted: "#5B6E80"
  blue-50: "#E8F1FA"
  blue-100: "#D3E5F5"
  blue-200: "#B9D3EA"
  blue: "#106EBE"
  blue-700: "#0B5A9E"
  blue-800: "#0A4A82"
  mint: "#0FFCBE"
  mint-soft: "#DCFEF3"
  mint-ink: "#04654C"
  driven: "#0A9A78"
  stale: "#8B9BAA"
  success: "#087A5B"
  success-soft: "#E0F5EE"
  warning: "#9A5205"
  warning-soft: "#FFF4E5"
  error: "#B4232F"
  error-soft: "#FDECEE"
typography:
  headline:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "1.5rem"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "-0.01em"
  figure:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "1.75rem"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "-0.01em"
    fontFeature: "tnum"
  dialog-title:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "1.25rem"
    fontWeight: 700
  title:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "1.0625rem"
    fontWeight: 600
    lineHeight: 1.3
  subtitle:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "1rem"
    fontWeight: 600
    lineHeight: 1.35
  body:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 400
    lineHeight: 1.5
    fontFeature: "tnum"
  body-sm:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.45
    fontFeature: "tnum"
  label:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.4
  table-head:
    fontFamily: "Barlow, system-ui, -apple-system, Segoe UI, Roboto, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 600
    letterSpacing: "0.04em"
rounded:
  tick: "2px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "20px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "16px"
  lg: "20px"
  xl: "24px"
  page-x: "28px"
components:
  button-primary:
    backgroundColor: "{colors.blue}"
    textColor: "{colors.paper}"
    rounded: "{rounded.pill}"
    padding: "6px 16px"
  button-primary-hover:
    backgroundColor: "{colors.blue-700}"
    textColor: "{colors.paper}"
  button-outlined:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.blue}"
    rounded: "{rounded.pill}"
    padding: "5px 16px"
  button-outlined-hover:
    backgroundColor: "{colors.blue-50}"
  nav-link:
    textColor: "{colors.ink-secondary}"
    rounded: "{rounded.pill}"
    padding: "0 14px"
    height: "36px"
  nav-link-hover:
    backgroundColor: "{colors.sunken}"
    textColor: "{colors.ink}"
  nav-link-active:
    backgroundColor: "{colors.blue-50}"
    textColor: "{colors.blue-700}"
  input:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
  card:
    backgroundColor: "{colors.paper}"
    rounded: "{rounded.lg}"
    padding: "20px"
  table-sheet:
    backgroundColor: "{colors.paper}"
    rounded: "{rounded.lg}"
  table-head:
    backgroundColor: "{colors.sunken}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.table-head}"
  table-row-hover:
    backgroundColor: "{colors.blue-50}"
  dialog:
    backgroundColor: "{colors.paper}"
    rounded: "{rounded.xl}"
  chip-planned:
    backgroundColor: "{colors.sunken}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: "24px"
    padding: "0 10px"
  chip-in-progress:
    backgroundColor: "{colors.blue-50}"
    textColor: "{colors.blue-700}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: "24px"
    padding: "0 10px"
  chip-completed:
    backgroundColor: "{colors.success-soft}"
    textColor: "{colors.success}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: "24px"
    padding: "0 10px"
  chip-live:
    backgroundColor: "{colors.mint-soft}"
    textColor: "{colors.mint-ink}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: "26px"
    padding: "0 10px"
  toggle-group:
    backgroundColor: "{colors.sunken}"
    rounded: "{rounded.pill}"
    padding: "3px"
  toggle-selected:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.blue-700}"
  tooltip:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.paper}"
    rounded: "{rounded.sm}"
  truck-marker:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    height: "28px"
    padding: "0 6px"
---

# Design System: Live Tracking

## Overview

**Creative North Star: "The Road Atlas Sheet"**

The fleet reads like the legend of a road atlas. Every truck and every ride is a legend entry: a symbol, a route line, and distances in tabular kilometres. The ground is cool map paper; content sits on white sheets framed by 1px hairlines, and the map itself is one more rounded sheet. Blue is the ink of action and of the planned road; mint is the small bright core that says something is live right now; a deeper teal marks the road a truck actually drove.

The system is dense on purpose. Dispatchers scan tables, the fleet list and the map at once, so rows stay tight (8–10px cell padding), figures are tabular everywhere, and chrome is a single white 60px bar. Shape carries state as well as colour, so every status reads without relying on hue alone. Motion is short and soft-landing, and disappears under reduced motion.

The world refuses the stock admin look of grey cards with a single blue button: depth comes from hairlines and a cool tonal ground rather than stacked shadows, and status comes from a shared symbol vocabulary rather than coloured text.

**Key Characteristics:**
- Cool map-paper ground (#F3F6F9) with white sheets on 1px hairlines and 16px corners.
- One symbol vocabulary for trucks across map markers, the fleet list, tables and chips.
- Blue planned route, teal driven path, mint live cores; each hue has one job.
- Barlow throughout with tabular figures; distances shown as an atlas scale bar.
- Pill navigation, pill buttons, pill chips; light theme only.

## Colors

A cool, low-saturation paper-and-ink base carrying one confident blue, one electric mint accent and one quiet road teal.

### Primary
- **Atlas Blue** (blue): actions (contained buttons, focus outline, selected inputs), selection, links (via blue-700), the planned route line on every map, the Free ring, the outer disc of the On a ride symbol, and the ride-count chart series. The blue-50 / 100 / 200 steps are its tints for selected rows, active nav, hover and unread notifications; blue-700 and blue-800 carry blue text on those tints.

### Secondary
- **Live Mint** (mint): an accent only. It appears as the core of the On a ride symbol, the 2px leading edge of a km scale's progress, the pulse ring (`lt-pulse`) around live dots, and as tints. Body text never sits on mint. **Mint Tint** (mint-soft) with **Mint Ink** (mint-ink) carries the Live connection chip and the text selection highlight; mint-soft is also the 3px halo around a "ride started" notification icon.

### Tertiary
- **Road Teal** (driven): the path a truck actually drove. It colours the recorded track line in ride history and the completed-ride dialog, and the km-per-day chart series (with a 0.12 area fill). It is never the planned route (that stays blue) and never text.

### Neutral
- **Map Paper** (ground): the app background and theme-color.
- **Sheet White** (paper): cards, table sheets, the top bar, dialogs, inputs, map controls, truck markers.
- **Sunken Paper** (sunken): table header band, toggle-group track, neutral and Planned chips, nav hover.
- **Hairline** (hairline): every sheet border, dividers, table rules, chart grid (dashed 3 4).
- **Strong Hairline** (hairline-strong): input and outlined-button borders, unselected truck markers, chart axes, scrollbars.
- **Atlas Ink** (ink): primary text, the scale-bar segments and frame, tooltips, the End marker, backdrop tint at 0.36.
- **Secondary Ink** (ink-secondary) and **Muted Ink** (ink-muted): secondary text, captions, axis labels, unfocused step labels.
- **Signal Grey** (stale): the dashed No signal ring only.
- **Status pairs** (success / success-soft, warning / warning-soft, error / error-soft): each strong colour is the text on its own soft tint, in chips and alerts. Completed rides use the success pair; reconnecting uses the warning pair.

### Named Rules
**The One Job Per Hue Rule.** Blue is the planned road and every action; teal is the road already driven; mint is "live now". A line that shows a recorded track is teal, a line that shows a route to follow is blue, and nothing else borrows either.

**The Mint Is Light, Not Ground Rule.** Mint appears as cores, rings, edges, pulses and soft tints. Text sits on mint-soft only in mint-ink; no text ever sits on full mint.

**The Driven Path Key Rule.** Wherever the teal driven line is drawn on a map, a "Driven path" key (an 18x4px teal bar plus the caption) sits with it, so teal never has to be decoded.

## Typography

**Display Font:** Barlow (with system-ui, -apple-system, Segoe UI, Roboto, sans-serif)
**Body Font:** Barlow, same stack
**Label/Mono Font:** none distinct; Barlow with tabular figures

**Character:** One road-sign grotesque in four weights (400, 500, 600, 700, self-hosted via Fontsource). Hierarchy comes from weight and size, not from a second family; the body sets `font-variant-numeric: tabular-nums` so plates, km and counts align in columns.

### Hierarchy
- **Headline** (700, 1.5rem, 1.2, -0.01em): page titles in the page header and "Live map".
- **Figure** (700, 1.75rem, 1.2, -0.01em): stat totals on dashboards; the map summary uses the same voice at 1.375rem.
- **Dialog title** (700, 1.25rem): dialog headers.
- **Title** (600, 1.0625rem, 1.3): selected-truck card and sheet titles.
- **Subtitle** (600, 1rem, 1.35): section and chart-card headings.
- **Body** (400, 0.9375rem, 1.5) and **Body small** (400, 0.875rem, 1.45): content and page subtitles.
- **Label** (600, 0.75rem): chips, role badge, marker plates, captions at 400 in ink-muted.
- **Table head** (600, 0.75rem, 0.04em, uppercase): column headers only, on the sunken band.

### Named Rules
**The Tabular Everything Rule.** Every figure (plates, km, counts, axis ticks) uses tabular numerals. Distances print with one decimal and "km".

**The Day-First Date Rule.** Dates read DD.MM.YYYY (with HH:mm when time matters); chart axes use DD.MM. Date pickers run on the Romanian locale.

## Layout

A 60px white top bar (brand symbol and name, pill nav, role badge, bell, log out) sits over a scrolling main area. Pages use the standard frame: 16px padding on small screens, 28px horizontal and 24px vertical from md up, capped at 1440px and centred. Each page opens with a header (title, optional one-line subtitle) and puts primary actions right-aligned in that header, 20px above the content.

The Map page is a two-column grid at md: a 360px legend panel (summary counts in a hairline-divided three-cell strip, then the truck list with its symbol key) and the map filling the rest, 16px gap and padding. The selected-truck card floats 16px from the map's top-left.

Spacing runs on MUI's 8px unit: 4px inside dense groups, 8px between controls, 16px between sheets, 20px card padding, 24px dialog side padding. Table rows are 10px (8px small) vertical padding; tables keep a 720px minimum and scroll sideways inside their sheet. Below md, the grid stacks to one column and the nav scrolls with a faded right edge; desktop is the priority.

## Elevation & Depth

Mostly flat: depth comes from the cool ground versus white sheets and from 1px hairlines. Shadows are reserved for things that float over other content (dialogs, popovers, menus, the selected-truck card, the selected marker) and for small raised controls on the map. Hover lift on contained buttons is a soft blue glow, not a grey drop.

### Shadow Vocabulary
- **Raised** (`box-shadow: 0 1px 2px rgba(14, 34, 51, 0.06), 0 4px 12px rgba(14, 34, 51, 0.06)`): map control groups, unselected truck markers, route endpoint badges, the selected toggle.
- **Floating** (`box-shadow: 0 2px 6px rgba(14, 34, 51, 0.08), 0 12px 32px rgba(14, 34, 51, 0.12)`): dialogs, popovers, autocomplete lists, the selected-truck card, the selected marker.
- **Action glow** (`box-shadow: 0 4px 12px rgba(16, 110, 190, 0.28)`): contained button hover.
- **Focus halo** (`box-shadow: 0 0 0 4px rgba(16, 110, 190, 0.14)`): focused inputs, with a 1px blue border.

### Named Rules
**The Sheets Lie Flat Rule.** Cards and table sheets carry a hairline, not a shadow. Only what floats over the map or the page gets a shadow.

## Shapes

Rounded throughout, by a fixed ladder: 8px for menu items and tooltips, 12px for inputs, alerts, menus and map control groups, 16px for cards, sheets, the map frame and notifications, 20px for dialogs, and full pills for buttons, nav links, chips, toggle groups and truck markers. The only square-ish forms are deliberate atlas devices: the km scale bar and the driven-path key at 2px.

Legend symbols are circles whose form carries state: a 2–3px blue ring on white (Free), a blue disc with a mint centre at 34% of the radius (On a ride), and a 2px dashed grey ring on white (No signal). Route lines are 5px with round joins and caps over a 9px white casing.

## Components

### Buttons
Calm pills that press in.
- **Shape:** full pill (999px), no ripple, no elevation at rest.
- **Primary:** contained Atlas Blue with white 600-weight text, 16px side padding (12px small at 30px tall, 22px large at 46px tall).
- **Hover / Focus:** contained hover darkens to blue-700 with the action glow; outlined hover turns the border blue on a blue-50 fill; text hover is a 7% blue wash. Press scales to 0.98 (icon buttons 0.94). Focus is a 2px blue outline offset 2px. Transitions run 200ms on the house curve.
- **Outlined:** white fill, strong-hairline border, blue text.

### Chips
Legend chips: a symbol plus a word, never colour alone.
- **Ride status:** 24px pill, 0.75rem/600. Planned is a grey-ring dot on sunken paper; In progress is the On a ride symbol (pulsing) on blue-50 with blue-700 text; Completed is a solid success dot on success-soft.
- **Live chip:** 26px pill on mint-soft with mint-ink text and an 8px pulsing mint-ink dot; it switches to the warning pair for "Connecting…" and "Reconnecting…".
- **Role badge:** 26px pill, hairline border, secondary ink.

### Cards / Containers
- **Corner Style:** 16px.
- **Background:** white on the map-paper ground.
- **Shadow Strategy:** none at rest; see Elevation.
- **Border:** 1px hairline.
- **Internal Padding:** 20px.

### Table Sheet
A white sheet with a 16px corner and hairline that holds a table. The header band is sunken paper with uppercase 0.75rem labels; rows hover and select to blue-50; the last row drops its rule; the first column gets 20px left inset. Availability cells pair the legend symbol with "Free" or "On a ride". Empty tables say what is missing and how to fill it.

### Inputs / Fields
- **Style:** white fill, 12px radius, strong-hairline border, darkening to ink-muted on hover.
- **Focus:** 1px blue border plus a 4px blue halo at 14%; the label turns blue-700. Date pickers match.

### Navigation
Pill links in the top bar: 36px tall, 14px side padding, 600 weight in secondary ink. Hover moves to ink on sunken paper; the active page is blue-700 on blue-50. Pill toggle groups (period selector) use a sunken track with a 3px inset, and the selected segment is a white pill with the raised shadow.

### Legend Symbol (signature)
The one truck-state vocabulary shared by the map markers, the fleet list, the table availability cells, the status chips and the brand mark. Blue ring = **Free**; blue disc with a mint core = **On a ride**; dashed grey ring = **No signal**. Each state has exactly one word, used in the key, every row and every marker title. No signal wins over Free or On a ride.

### Truck Marker
A 28px white pill on the map holding the 14px legend symbol; the plate slides out (max-width transition) on hover, focus or selection. Selected markers take a 2px blue border and the floating shadow; No signal markers drop to 0.75 opacity.

### Km Scale
Distance progress drawn as an atlas scale bar: a 1px ink frame at 2px radius, alternating ink and paper kilometre segments (3–6 segments, chosen from 0.25 to 100 km steps), with progress laid over it in blue and a 2px mint leading edge. The full version adds tick labels, the total in km, and "x km driven / y km left"; a 6px compact version sits in fleet-list rows. Width changes animate over 260ms.

### Map
The custom Mapbox style inside a 16px hairline frame. Route layers keep `line-emissive-strength: 1` on both casing and line so they stay vivid under the style's lighting. Start is a white badge with a blue ring and origin icon; End is an ink badge with a white ring and finish flag. Navigation controls are white 34px tiles in a 12px hairline group with the raised shadow, hovering to blue-50.

### Charts
Hairline grid dashed 3 4, strong-hairline axes, left axis line hidden, muted tabular tick labels, legends hidden in favour of the card heading. Ride counts are blue bars with 6px corners; kilometres per day is a teal line with a 0.12 area. An empty period overlays a small hairline card saying so.

### Motion
Three durations, one curve: 150ms (fast: notification cards, map control hover), 200ms (base: buttons, inputs, rows, markers, toggles) and 260ms (slow: page and dialog entry, km scale) on `cubic-bezier(0.22, 1, 0.36, 1)`. Pages fade-rise (`lt-rise`: from opacity 0.4, 6px down); dialogs, the login card and the selected-truck card pop (`lt-pop`: from opacity 0.4, 8px down, scale 0.98). Toasts slide in from the right, top-right anchored. Live dots pulse a mint ring every 2s. Under `prefers-reduced-motion: reduce` every animation and transition is cut to 0.01ms with a single iteration.

## Do's and Don'ts

### Do:
- **Do** draw every truck state with the legend symbol plus its one word: Free, On a ride, No signal.
- **Do** colour planned routes Atlas Blue and recorded tracks Road Teal (#0A9A78), and put the "Driven path" key next to any map that shows the teal line.
- **Do** keep `line-emissive-strength: 1` on every route layer, casing included.
- **Do** sit content on white sheets with a 1px hairline (#D7E0E8) and 16px corners on the map-paper ground.
- **Do** use tabular figures for all numbers and DD.MM.YYYY for dates.
- **Do** use the 150/200/260ms durations on cubic-bezier(0.22, 1, 0.36, 1), and let reduced motion cut them to near zero.
- **Do** keep the brand commitments: blue + mint palette, light theme, rounded shapes.

### Don't:
- **Don't** put text on full mint (#0FFCBE); use mint-soft with mint-ink when a live label needs a ground.
- **Don't** use the driven teal for planned routes, actions or text, or blue for a recorded track.
- **Don't** signal state with colour alone; every status pairs a shape and a word.
- **Don't** add shadows to resting cards or table sheets; shadows belong to things that float.
- **Don't** start entry animations from opacity 0; fade-rise and pop start from 0.4.
- **Don't** add a dark theme or square-cornered surfaces.
