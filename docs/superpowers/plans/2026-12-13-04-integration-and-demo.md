# Plan 4: Merge, Integrate, and Demonstrate the Full App

**Goal:** Merge the six feature PRs in dependency order, reconcile the few
cross-track adapters/configuration points, and prove the complete dispatcher to
driver ride flow from a clean Compose stack.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md`.

**Depends on:** PRs #1–#6 being reviewed and the owners resolving requested
changes. This plan follows A1, A2, A3, B1, B2, and B3; it does not add another
feature track.

## Current PR state

State checked on 2026-12-13. All six PRs report `CLEAN` merge state and no GitHub
status checks. PRs #1–#3 are drafts. PR #6 targets the `a2-vehicles-drivers`
branch, while the other five target `main`.

| PR | Plan | Current base | Dependency / merge condition |
|---|---|---|---|
| [#4 A1: Auth and login](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/4) | A1 | `main` | First; A2 calls the internal auth API. |
| [#5 A2: Vehicles and drivers](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/5) | A2 | `main` | After A1. Provides fleet APIs and `/internal/vehicles`. |
| [#3 B2: Tracking](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/3) | B2 | `main` | Independent of fleet implementation; merge before the complete event-path run. |
| [#6 A3: Rides](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/6) | A3 | `a2-vehicles-drivers` | After A2; retarget to `main` once A2 is merged, then review the updated diff. |
| [#1 B1: GPS simulator](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/1) | B1 | `main` | After A2, A3, and B2 for a working ride event path. |
| [#2 B3: Maps and history](https://github.com/Steopei-Cristian/LiveTrackingTPJAD/pull/2) | B3 | `main` | After A2, A3, and B2; reconcile its fleet/history API adapters before merge. |

Merge each PR after its owner review and required checks pass. Remove draft
status from #1–#3 when they are ready for review. PR #6 must not remain based on
the A2 feature branch after A2 merges; retarget it to `main` and verify the PR
contains only A3 changes.

## Cross-track integration work

1. **Use one frontend API layer.** B3 currently has Track-B-owned adapters in
   `features/map/fleetMapApi.ts` and `features/history/historyApi.ts`, because
   A2/A3 were not merged when B3 was written. Reuse A2's vehicle/driver/summary
   hooks and A3's `useRideHistory` where they match. Keep B3's tracking-path
   query in its tracking feature. Preserve query keys/invalidation and the
   existing API response contracts.
2. **Check simulator configuration.** B1 now always loads vehicles from
   `/internal/vehicles`; the old `SIMULATOR_VEHICLE_SOURCE` setting in Compose
   and `.env.example` is obsolete. Remove or clearly deprecate it, then confirm
   the simulator waits for fleet and tracking health before announcing startup.
3. **Check the gateway path.** Exercise both `/api/tracking/**` and the bare
   `/ws` STOMP endpoint through gateway 8080. Confirm `/internal/**` remains
   unreachable through the gateway.
4. **Keep the contracts aligned.** The current Java and TypeScript contracts
   cover the planned endpoints and event payloads. Do not add a new contract
   unless integration exposes a real mismatch; if one is needed, update both
   mirrors together and notify both track owners.

## Tasks

### Task 1: Merge the dependency chain

Merge A1 (#4), then A2 (#5). Retarget A3 (#6) to `main`, inspect its diff, and
merge it. Merge B2 (#3) before the full-stack event check. Then merge B1 (#1)
and B3 (#2) after the adapter/configuration work above. Keep the local branches
and PRs available until their merged revisions are verified on `main`.

### Task 2: Reconcile B3 with A2 and A3

Remove duplicate fleet/history requests where the Track A hooks already match.
Confirm the live map receives A2's vehicle, driver, fleet-summary, and ride
responses; the history screen uses A3's completed-ride response; and the driver
ride screen still renders B3's `RideLiveMap`. Run the frontend test suite and
production build after the reconciliation.

### Task 3: Verify the build and service configuration

From the merged `main`:

- Run `mvn verify` with Docker available for Testcontainers.
- In `frontend/`, run `npm ci`, `npm test`, `npm run build`, and `npm run lint`.
- Review `.env.example`; create an ignored root `.env` and set `MAPBOX_TOKEN` to
  a Mapbox public token. Keep credentials out of commits.
- Build and start with `docker compose up --build -d --wait`; confirm the
  one-shot `keygen` exits successfully and every long-running service is
  healthy.
- Check the app at `http://localhost:3000`, gateway at `http://localhost:8080`,
  and RabbitMQ management at `http://localhost:15672`.

Use a disposable Compose project/database for the clean-start check so existing
local Postgres data is not removed. Do not use `docker compose down -v` against
a developer's existing stack as part of routine verification.

### Task 4: Dispatcher to driver acceptance flow

Using the seeded dispatcher credentials in
`contracts/src/main/resources/seed/users.json`:

1. Log in as dispatcher and confirm `/map`, `/rides`, `/vehicles`, and
   `/drivers` load.
2. Confirm seeded trucks and drivers appear; create and edit a vehicle and
   driver, then confirm a newly created driver's login works.
3. Create a ride between two reachable points. Confirm route lookup stores
   route geometry, distance, and duration; assign a free truck and driver.
4. Confirm suggested trucks order known positions by distance and place trucks
   without a position last.
5. Log in as the assigned driver, open Current ride, and start it. Confirm the
   dispatcher map and driver's map receive live positions over their allowed
   STOMP topics.
6. Wait for the simulator to finish the route. Confirm the ride becomes
   `COMPLETED`, the truck remains parked at the destination, and driver History
   shows the driven path oldest point first.

### Task 5: Security, recovery, and final report

- Verify a missing/invalid token gets a JSON 401; wrong role and wrong driver
  ownership get JSON 403; and internal endpoints are not exposed through the
  gateway.
- Confirm a dispatcher can subscribe to `/topic/positions`; a driver can only
  subscribe to `/topic/drivers/{their auth user id}`.
- Restart the simulator during a disposable in-progress ride. Confirm
  `simulator.started` resets the fleet ride to `PLANNED` and removes the
  incomplete tracking path; completed ride history remains.
- Check stale-position display after 10 seconds and automatic STOMP
  reconnection.
- Update the README with the final seed login instructions, required Mapbox
  token, startup command, and verified demo steps. Record test/build outcomes
  and any remaining known limitation.

## Acceptance

- A clean Compose project starts all services healthy with only a public
  Mapbox token supplied.
- A dispatcher can log in, manage fleet records, create/assign a ride, and see
  the truck move live.
- The assigned driver can log in, start the ride, see only their own live
  truck, and view the completed route in history.
- The six feature PRs are merged into `main`, the merged backend and frontend
  checks pass, and the README demo steps match the verified app.

## Is another feature plan needed?

Yes. Validating this plan against the six PRs showed that three spec features
belonged to the joint final plan of the agreed split and were built by no PR:
the fleet summary endpoint (the dispatcher map depends on it), truck suggestion,
and resetting rides when the simulator restarts. They are covered by
[Plan 5: Cross-track features](2026-12-13-05-cross-features.md). Run Tasks 4
and 5 of this plan after Plan 5 is merged.
