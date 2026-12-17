---
version: 1
slug: "frontend-src"
primary_target: "frontend/src"
related_targets: []
---

# Surface brief: Live Tracking app (all screens, both roles)

Scope: the whole authenticated app plus login. Mode: Operate. Audience: dispatcher at a desktop and drivers (desktop demo first). Task: create, assign and follow rides; manage vehicles and drivers; read stats; drivers start and follow their ride. Constraints: pinned blue #106EBE and mint #0FFCBE, light theme, rounded shapes, subtle motion with reduced-motion respected, density over air, MUI theme carries the system.

## Direction contract

THESIS: The fleet reads like a road atlas legend. Every truck and ride is a legend entry (symbol, route line, distances in tabular km). This refuses the stock admin look of grey cards with a blue button.

OWN-WORLD: A cool map-paper ground (#F3F6F9) with white sheets framed by 1px hairlines (#D7E0E8) and 14–16px radii. Ink is #0E2233. Blue #106EBE carries actions, selection and route lines. Mint #0FFCBE appears only as a live/active core or ring, never as a text ground. Barlow is used throughout with tabular figures. Pill nav and pill buttons.

STORY: Dispatchers see at a glance which trucks are free, on a ride or silent, then act from tables and dialogs without hunting. Drivers see their next step and one primary action.

FIRST VIEWPORT: A white 60px top bar holds the brand mark, pill nav, bell and log out. On the Map page, a left 360px legend panel shows summary counts, then the fleet as legend rows with symbols, plate, driver and route. The map fills the rest, with rounded corners, floating controls and a selected-ride card. Primary actions sit top right of each page header.

FORM: candidate 5 of 7 (Road Atlas Sheet); seed: b8220e372432b000. Signature move: legend symbols (ring = free, filled blue with mint core = on ride, dashed grey = no signal) shared by the map markers, the fleet list and the status chips; distance progress drawn as a km scale bar. Motion grammar: 150–220ms ease-out for hover, press and selection; a fade-rise for page and dialog transitions; toasts slide in from the right; all of it is disabled under reduced motion.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
