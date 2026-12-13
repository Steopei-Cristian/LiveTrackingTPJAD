# Track B, Plan 3: Live Maps and Driver History Implementation Plan

**Goal:** Dispatchers see and follow the live fleet on a map; drivers see only
their truck during a ride and can inspect the completed path of past rides.

**Architecture:** The frontend subscribes to the authorized STOMP topics from
tracking-service, keeps live messages in a small vehicle-keyed store, and
renders Mapbox maps. REST data remains in TanStack Query. Map, live, and
history feature code belongs to Track B.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md`
sections 7.3, 9 and 11.

**Depends on:** foundation plan. The UI can be built against existing
`frontend/src/contracts/` and stubs while B1/B2 and Track A are in progress.
Full integration depends on B2 and A2; driver history integration also uses
the `useRideHistory` interface from A3.

## Shared-file boundary

Do not edit `frontend/src/contracts/`, `src/app/`, `src/api/`, `src/auth/`,
`src/main.tsx`, `src/config.ts`, or dispatcher/driver page files owned by A
except `MapPage.tsx` and `HistoryPage.tsx`. Keep `RideLiveMap` props exactly
`{ ride: RideResponse }`; it is consumed by A3. Ask both owners before a
cross-contract change.

## Fixed interfaces

- `frontend/src/contracts/live.ts` defines `PositionMessage` and `topics`;
  consume those names and fields as written.
- Live state is keyed by `vehicleId`, updated without touching the TanStack
  Query cache. Expose a small subscription API suitable for React
  `useSyncExternalStore`; store each position's local receive time separately
  from server `recordedAt` so a truck can be marked stale after 10 seconds.
- A STOMP client uses `config.wsUrl`, sends `Authorization: Bearer <token>` in
  CONNECT headers, reconnects automatically, and resubscribes by role:
  dispatcher to `topics.positions`, driver to `topics.driver(session.userId)`.
  Show a reconnecting state while disconnected.
- `MapPage` consumes vehicles, drivers, and fleet summary from Track A2. A
  selected truck shows its details and current ride route; selecting locks the
  camera to the truck, map drag releases the lock, and an Unlock control is
  available.
- `RideLiveMap({ ride })` draws `ride.route`; it shows the latest position for
  `ride.vehicleId` when the ride is in progress and fits route bounds when it
  is planned or no live position is available.
- `HistoryPage` consumes completed rides from A3's `useRideHistory()` and fetches
  `/api/tracking/rides/{id}/track` as `RideTrackResponse` when a row is opened.
  The selected ride shows its driven path in chronological order.
- All maps use `config.mapboxToken`; a missing token has a readable empty map
  state and must not break navigation or non-map content.

## Tasks

### Task 1: Live position store

Create a small store with `getSnapshot`, `subscribe`, and position update
operations, keyed by vehicle id. Ignore malformed messages. Expose a React hook
that gives components stable snapshots and a stale indicator after 10 seconds.
Test insert/update behavior, multiple vehicles, stale state, and unsubscribe.

### Task 2: STOMP connection lifecycle

Create the client lifecycle that reads the current session, connects with the
token in STOMP CONNECT headers, subscribes to the correct destination for the
role, parses `PositionMessage`, and updates the store. Reconnect automatically
and re-subscribe; disconnect and clear handlers on logout or unmount. Do not
put tokens in URLs or logs.

Test destination selection, message decoding, reconnect/resubscribe, invalid
payload handling, and cleanup with a mock STOMP client. Surface connection
state to the map shell.

### Task 3: Map primitives and truck markers

Add reusable map primitives in `features/map`: a map using `react-map-gl`,
route line rendering, and truck markers rotated to heading. Color markers by
free/busy state from vehicle data, grey out stale or positionless trucks, and
keep coordinates in `{lat, lon}` order at the API boundary while translating
to Mapbox `[lon, lat]` arrays only in map rendering.

Test coordinate conversion, marker heading/state mapping, route bounds, and
the no-token empty state. Mock the Mapbox canvas for component tests.

### Task 4: Dispatcher fleet map

Replace `MapPage` placeholder with the live fleet map and side panel showing
fleet summary and truck list. Selecting a truck highlights it, displays its
details and assigned ride route when available, and locks camera follow.
Dragging the map or choosing Unlock releases camera follow. Include the
reconnecting indicator and useful empty/loading/error states.

Test live marker updates, selection, lock/unlock behavior, and disconnected
status. Do not change A2 API hooks or route definitions.

### Task 5: Ride map and history

Replace the `RideLiveMap` stub with a route/live map for the A3 current-ride
page. Replace `HistoryPage` placeholder with a list of the driver's completed
rides; opening a ride fetches its track and displays the route and driven path.
Show loading, empty, and readable API error states. The dispatcher and driver
map surfaces must use the same shared map primitives.

Test the planned and in-progress ride map, live position updates, empty
history, selecting a history row, chronological track rendering, and API
errors. Mock A3's `useRideHistory` interface where needed so this work can
proceed before A3 lands.

### Task 6: Integration check

Once B2, A2, and A3 are merged, run the stack with a Mapbox token. Confirm a
dispatcher sees all seeded trucks, selects and follows one, and loses the lock
after a drag. Start a ride as its driver and confirm only that driver's map
receives the private live feed. Complete it and confirm History displays the
recorded route. Check stale markers and reconnection behavior by interrupting
the WebSocket connection.

## Acceptance

- Dispatcher and driver subscribe only to their authorized topic.
- A live position update redraws map markers without refetching fleet tables.
- A truck with no update for 10 seconds is visually stale.
- Ride history renders the tracked path oldest point first and handles no
  points gracefully.
- Missing Mapbox configuration does not block the rest of the app.
