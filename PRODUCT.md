# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **Dispatcher**: works at a desktop, watching the live map of the fleet around Cluj-Napoca and managing rides, vehicles and drivers. Their job is to create rides, assign a free truck and a driver, and follow progress.
- **Driver**: signs in to see their current ride's route, start it, follow it live and review past rides.

The primary audience for this version is a graded school-project demo shown on desktop. Desktop widths are what matter. Mobile layouts only need to stay usable, not polished (confirmed 2026-12-17).

## Product Purpose

Live tracking of simulated trucks. Spring Boot microservices feed a React + Mapbox frontend over STOMP. Success means the demo runs end to end: rides are created with real road routes, assigned, driven by the simulator at 10× speed and visible live to both roles, with stats dashboards and ride notifications for the dispatcher.

## Operating Context

- The dispatcher's day: map → rides (create in two steps with a route preview, assign, open completed rides) → vehicles and drivers CRUD → stats dashboard (period selector, totals, charts, per-driver and per-truck tables). A notification bell surfaces ride events as toasts.
- The driver's day: current ride (route, start ride, live map) → history (driven path) → personal dashboard.
- Seed data: five trucks `CJ-01-TRK` to `CJ-05-TRK` and three drivers (Andrei Pop, Maria Ionescu, Vlad Mureșan).
- Romanian context: dates are better shown in Romanian or ISO format than in US MM/DD/YYYY.

## Capabilities and Constraints

- Stack: Vite, React 19, TypeScript, MUI 9, MUI X Charts and Date Pickers, TanStack Query, react-map-gl/mapbox, Vitest, oxlint.
- Maps use the custom Mapbox style `mapbox://styles/toninegrea12/cmxlxc0mq004n01s5agt18aih`. Route layers need `line-emissive-strength: 1`.
- Without a Mapbox token, the maps show an "Add a Mapbox public token" alert instead.

## Brand Commitments

- Colour palette pinned by the user: blue `#106EBE` and mint `#0FFCBE`. Mint is an accent, never a ground for body text.
- Rounded buttons, cards and sections. Minimalist, modern, clean and professional.
- Subtle motion only (hover/press, page and dialog transitions, toasts), respecting `prefers-reduced-motion`.
- Light theme (confirmed 2026-12-17).
- Must not feel too sparse: tables, forms and the map keep working density.

## Evidence on Hand

Seed users, trucks and simulator-driven rides only. There are no real customers, metrics or testimonials, and none may be invented.

## Product Principles

1. The map and the live state lead; chrome stays out of the way.
2. One consistent component vocabulary across both roles.
3. Density over air: dispatchers scan tables and lists quickly.
4. Status is always legible: ride states and live/offline must read at a glance without relying on colour alone.
