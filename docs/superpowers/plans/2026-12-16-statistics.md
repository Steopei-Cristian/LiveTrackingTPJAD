# Statistics Dashboards Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dispatcher and driver dashboards with ride counts, distance driven (measured by PostGIS) and per-truck/per-driver figures for a chosen period.

**Architecture:** tracking-service measures driven distance per ride from `ride_points` on request (internal endpoint). fleet-service computes all statistics from `rides` and calls tracking for distances, falling back to planned distances. The frontend renders two dashboard pages with a period switch and MUI X charts.

**Tech Stack:** Java 21, Spring Boot 3.5, Spring Data JPA, JdbcTemplate + PostGIS, RestClient, JUnit 5, Mockito, Testcontainers; React 19, TypeScript, MUI 9, `@mui/x-charts` 9, `@mui/x-date-pickers` 9 + `dayjs`, TanStack Query, Vitest.

**Spec:** `docs/superpowers/specs/2026-12-16-stats-and-notifications-design.md` (sections 2, 3, 5.1, 5.2, 5.4, 6).

## Global Constraints

- Already done on the branch (do not redo): contract records `StatsResponse` (nested `RideCounts`, `DistanceTotals`, `DayStats`, `TruckStats`, `DriverStats`), `DrivenDistanceRequest(List<UUID> rideIds)`, `DrivenDistanceResponse(UUID rideId, double drivenM)`, `InternalPaths.RIDES_DRIVEN_DISTANCE = "/internal/rides/driven-distance"`; TS `StatsResponse` in `frontend/src/contracts/api.ts`; gateway route `/api/stats/**`; fleet `SecurityConfig` (`GET /api/stats/me` DRIVER, `/api/stats` DISPATCHER); routes `paths.dashboard = '/dashboard'`, `paths.driverDashboard = '/my-dashboard'` with placeholder pages `DashboardPage`, `DriverDashboardPage`; npm deps installed.
- Do not edit files owned by the notifications plan: anything under `notifications`, `DriverRideService`, `RideCompletedListener`, tracking `RabbitConfig`/`TrackingEventListener`/`StompSecurityConfiguration`, `MapPage.tsx`, `RidesPage.tsx`, `AppLayout.tsx`, `AppRouter.tsx`, contracts.
- Time zone: `ZoneId.of("Europe/Bucharest")`. Dates are inclusive calendar days.
- Error copy: `"The start date must be on or before the end date."` (400), `"Driver not found."` (404), `"This account is not a driver."` (403).
- Km values rounded to one decimal (`Math.round(km * 10) / 10.0`).
- Copy for the fallback note: `"Distances are planned distances; the driven paths could not be loaded."`
- Testcontainers with Colima: `export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`. Classes named `*IT` run under failsafe (`-Dit.test=`), others under surefire (`-Dtest=`).

## Review Focus

- A ride completed at 23:30 Bucharest time on `to` counts; one at 00:10 the next day does not (UTC timestamps cross midnight differently) — Task 3 tests it.
- All time with no completed rides at all: `from = to = today`, one zero `perDay` entry, no exception — Task 3.
- tracking-service returns 5xx or is down: response still 200 with planned distances and `distanceMeasured: false` — Task 3.
- A ride whose truck or driver was deleted (`vehicle_id`/`driver_id` null) counts in totals but not in `perTruck`/`perDriver` — Task 3.
- Custom range with To before From cannot be submitted from the UI; Last 7 days sends today and 6 days before — Task 5.

---

### Task 1: Driven distance in tracking-service

**Files:**
- Modify: `tracking-service/src/main/java/com/livetracking/tracking/position/TrackingRepository.java`
- Modify: `tracking-service/src/main/java/com/livetracking/tracking/position/TrackingDataService.java`
- Create: `tracking-service/src/main/java/com/livetracking/tracking/api/RideDistanceController.java`
- Test: `tracking-service/src/test/java/com/livetracking/tracking/TrackingServiceApplicationTests.java` (add tests; it already runs PostGIS and RabbitMQ in Testcontainers)

**Interfaces:**
- Produces: `POST /internal/rides/driven-distance` with body `DrivenDistanceRequest`, returning `List<DrivenDistanceResponse>` — one entry per ride with ≥ 2 points.

- [ ] **Step 1: Write the failing tests** in `TrackingServiceApplicationTests`, inserting `ride_points` rows directly with `JdbcTemplate` (`ST_SetSRID(ST_MakePoint(lon, lat), 4326)::geography`):
  - `drivenDistanceFollowsRecordedOrderNotInsertOrder`: ride R with points inserted in this id order: A (46.00, 23.00, t=10:00:00), B (46.02, 23.00, t=10:00:02), C (46.01, 23.00, t=10:00:01). Ordered by time the path is A→C→B ≈ 2224 m; by id it would be ≈ 3336 m. POST `{"rideIds":[R]}` → `$[0].rideId == R`, `$[0].drivenM` within 2224 ± 5.
  - `drivenDistanceLeavesOutRidesWithFewerThanTwoPoints`: ride S with one point and an unknown ride T → response `[]`.
  - `drivenDistanceOfNoRidesIsEmpty`: `{"rideIds":[]}` → 200 `[]`.
- [ ] **Step 2: Run them, expect FAIL (404)**: `mvn -pl tracking-service -am test -Dtest=TrackingServiceApplicationTests -Dsurefire.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement** `List<DrivenDistanceResponse> drivenDistances(List<UUID> rideIds)` in `TrackingRepository` with the spec's SQL (`WHERE ride_id = ANY(?)` via a `java.sql.Array` of uuid, `GROUP BY ride_id HAVING count(*) >= 2`); return empty without querying when the list is empty. Expose it through `TrackingDataService.drivenDistances` and a `RideDistanceController` modelled on `NearestVehicleController` (`@PostMapping(InternalPaths.RIDES_DRIVEN_DISTANCE)`, `@Valid @RequestBody DrivenDistanceRequest`). `/internal/**` is already `permitAll` in tracking security.
- [ ] **Step 4: Run the tests, expect PASS** (same command).
- [ ] **Step 5: Commit** `feat(tracking): measure driven distance of rides with PostGIS`

### Task 2: Tracking client call in fleet-service

**Files:**
- Modify: `fleet-service/src/main/java/com/livetracking/fleet/tracking/TrackingClient.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/tracking/TrackingClientTest.java`

**Interfaces:**
- Produces: `Map<UUID, Double> drivenDistances(List<UUID> rideIds)` — metres per ride id; rides missing from the map had < 2 points. Throws `UpstreamException("The tracking service could not be reached.")` on 5xx or connection failure. Empty input returns an empty map without a request.

- [ ] **Step 1: Failing tests** (same `MockRestServiceServer` style as the existing nearest tests): `drivenDistancesMapsTheResponseByRide` (POST to `/internal/rides/driven-distance` with body `{"rideIds":[R1,R2]}`, response `[{"rideId":R1,"drivenM":8119.3}]` → map `{R1: 8119.3}`); `drivenDistancesThrowsUpstreamOnServerError`; `drivenDistancesOfNoRidesSendsNoRequest`.
- [ ] **Step 2: Run, expect FAIL**: `mvn -pl fleet-service -am test -Dtest=TrackingClientTest -Dsurefire.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement** following `nearest(...)`.
- [ ] **Step 4: Run, expect PASS.**
- [ ] **Step 5: Commit** `feat(fleet): fetch driven distances from tracking`

### Task 3: Statistics service and endpoints in fleet-service

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/stats/StatsService.java`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/stats/StatsController.java`
- Create (if no 400 exception exists): `fleet-service/src/main/java/com/livetracking/fleet/common/BadRequestException.java`, mapped to 400 in `GlobalExceptionHandler`
- Modify: `fleet-service/src/main/java/com/livetracking/fleet/ride/RideRepository.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/stats/StatsServiceTest.java`, `fleet-service/src/test/java/com/livetracking/fleet/stats/StatsControllerTest.java`

**Interfaces:**
- Consumes: `TrackingClient.drivenDistances` (Task 2); `Clock` bean from `ClockConfig`; `DriverRepository.findByUserId`, `VehicleRepository`, `DriverRepository.findAllById`.
- Produces:
  - `StatsResponse fleetStats(LocalDate from, LocalDate to, UUID driverId)` — `driverId` null = fleet-wide (fills `perTruck`, `perDriver`); non-null = that driver (404 if unknown; empty `perTruck`/`perDriver`).
  - `StatsResponse driverStats(UUID userId, LocalDate from, LocalDate to)` — resolves the driver by user id (403 if none); empty `perTruck`/`perDriver`.
  - `GET /api/stats?from&to&driverId` → `fleetStats`; `GET /api/stats/me?from&to` → `driverStats(jwt.getSubject())`. `from`/`to` are `@RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate`.
  - Repository additions: `List<Ride> findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(RideStatus, Instant, Instant)`, the same with `DriverId`, `Optional<Ride> findFirstByStatusOrderByCompletedAtAsc(RideStatus)` and its `DriverId` variant, `long countByStatusAndDriverId(RideStatus, UUID)`.

Rules (spec 3.2–3.3): period start = `from` (or the Bucharest date of the first completed ride, or today if none), end = `to` (or today); `from > to` → `BadRequestException` with the exact copy. Query window = `[start 00:00 Bucharest, (end+1) 00:00 Bucharest)`. Distance per ride = driven metres from tracking if present, else `distanceM`; if tracking throws `UpstreamException`, use `distanceM` for all and `distanceMeasured = false`. `perDay` covers every date start..end. `perTruck`/`perDriver` sorted by km desc, only non-null ids that still exist.

- [ ] **Step 1: Failing service tests** (`StatsServiceTest`, Mockito, fixed clock `2026-12-16T12:00:00Z`):
  - `countsCompletedRidesInThePeriodAndCurrentInProgressAndPlanned`: 2 completed in period, `countByStatus` IN_PROGRESS=1, PLANNED=2 → `rides == (2,1,2)`.
  - `usesDrivenDistanceAndFallsBackToPlannedForRidesWithoutPoints`: R1 driven 8119.3 m, R2 absent with `distanceM` 5000 → `totalKm 13.1`, `averageKmPerRide 6.6`, `distanceMeasured true`.
  - `fallsBackToPlannedDistancesWhenTrackingIsDown`: client throws `UpstreamException` → planned km, `distanceMeasured false`.
  - `queryWindowUsesBucharestMidnight`: `from = to = 2026-12-15` → repository called with `2026-12-14T22:00:00Z` and `2026-12-15T22:00:00Z` (EET, UTC+2).
  - `zeroFillsEveryDayOfThePeriod`: 2026-12-10..2026-12-16 with one ride on the 12th → 7 `perDay` entries, the 12th has `completedRides 1`.
  - `allTimeStartsAtTheFirstCompletedRide` and `allTimeWithNoRidesIsJustToday` (`from == to == 2026-12-16`, one zero entry).
  - `fleetWideFillsPerTruckAndPerDriverSortedByKmAndSkipsDeleted`: a ride with null `vehicleId` counts in totals, not in `perTruck`.
  - `oneDriverHasNoPerTruckOrPerDriver` and `unknownDriverIs404`; `driverStatsResolvesTheDriverFromTheUserId`; `accountWithoutDriverIs403`; `startAfterEndIs400`.
- [ ] **Step 2: Run, expect FAIL**: `mvn -pl fleet-service -am test -Dtest='StatsServiceTest' -Dsurefire.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement** `StatsService` and the repository methods.
- [ ] **Step 4: Failing controller tests** (`StatsControllerTest`, `@WebMvcTest(StatsController.class)` + `@Import({SecurityConfig.class, GlobalExceptionHandler.class})`, `@MockitoBean StatsService`, JWT as in `FleetSummaryControllerTest`): dispatcher `GET /api/stats?from=2026-12-10&to=2026-12-16&driverId=…` passes the parsed values; driver on `/api/stats` → 403; dispatcher on `/api/stats/me` → 403; driver `/api/stats/me` passes `sub`; no token → 401; `from=2026-13-01` → 400; service `BadRequestException` → 400 with `$.message` = the exact copy.
- [ ] **Step 5: Implement** `StatsController`; run both test classes, expect PASS.
- [ ] **Step 6: Commit** `feat(fleet): statistics endpoints for dispatcher and driver`

### Task 4: Frontend statistics data layer

**Files:**
- Create: `frontend/src/features/stats/periods.ts`, `frontend/src/features/stats/statsApi.ts`
- Test: `frontend/src/features/stats/periods.test.ts`

**Interfaces:**
- Produces:
  - `type PeriodKind = 'LAST_7' | 'LAST_30' | 'ALL' | 'CUSTOM'`; `interface Period { kind: PeriodKind; from?: string; to?: string }` (from/to only for CUSTOM, `YYYY-MM-DD`).
  - `periodRange(period: Period, today: Dayjs): { from?: string; to?: string }` — LAST_7 → today−6..today; LAST_30 → today−29..today; ALL → `{}`; CUSTOM → its dates.
  - `useStats(args: { period: Period; driverId?: string | null; mine?: boolean })` → TanStack query of `StatsResponse`; key `['stats', mine ? 'me' : 'fleet', from, to, driverId ?? null]`; URL `/api/stats/me` or `/api/stats` with only the present params, via the existing `api()` helper in `frontend/src/api/http.ts`.

- [ ] **Step 1: Failing tests** `periods.test.ts`: with today `2026-12-16`: LAST_7 → `{from:'2026-12-10', to:'2026-12-16'}`; LAST_30 → `{from:'2026-11-17', to:'2026-12-16'}`; ALL → `{}`; CUSTOM 2026-12-01..2026-12-05 → same dates.
- [ ] **Step 2: Run, expect FAIL**: `cd frontend && npx vitest run src/features/stats`
- [ ] **Step 3: Implement** both files.
- [ ] **Step 4: Run, expect PASS. Commit** `feat(frontend): statistics period helpers and query`

### Task 5: Dashboard pages

**Files:**
- Create: `frontend/src/features/stats/PeriodSelector.tsx`, `StatsTotals.tsx`, `StatsCharts.tsx`, `PerDriverTable.tsx`, `PerTruckSection.tsx`, `StatsDashboard.tsx`
- Modify: `frontend/src/pages/DashboardPage.tsx`, `frontend/src/pages/DriverDashboardPage.tsx`
- Test: `frontend/src/pages/DashboardPage.test.tsx`, `frontend/src/pages/DriverDashboardPage.test.tsx`

**Interfaces:**
- Consumes: `useStats`, `Period`, `periodRange` (Task 4).
- Produces: `StatsDashboard({ mine }: { mine: boolean })` used by both pages. `PeriodSelector({ value, onChange }: { value: Period; onChange: (p: Period) => void })` — `ToggleButtonGroup` "Last 7 days" / "Last 30 days" / "All time" / "Custom range"; Custom shows two MUI X `DatePicker`s labelled "From" and "To" inside a `LocalizationProvider` with `AdapterDayjs`; To has `minDate` = From; the period changes only when both dates are set.

Layout: period selector; optional driver chip; totals cards (Completed rides, Total km, Average km per ride, In progress (now), Planned (now)); `BarChart` of completedRides per day and `LineChart` of km per day; dispatcher fleet-wide also shows `PerDriverTable` (click a row → filter, chip "Andrei Pop" with delete icon clears) and `PerTruckSection` (table + `BarChart` of km per plate). `distanceMeasured === false` shows an `Alert` with the exact copy. Loading spinner; error shows the server message.

- [ ] **Step 1: Failing tests** (mock `fetch` as in `RidesPage.test.tsx`; mock `@mui/x-charts` components to simple `div`s with `data-testid` if they fail under jsdom):
  - `DashboardPage`: first request is `/api/stats?from=<today-6>&to=<today>`; clicking "All time" requests `/api/stats` with no params; clicking a driver row requests `…&driverId=d1` and shows the chip; deleting the chip drops `driverId`; totals show "412.6"; `distanceMeasured:false` shows the note; per-truck plate "CJ-01-TRK" is listed.
  - `DriverDashboardPage`: requests `/api/stats/me?from=…&to=…`; shows no per-truck section and no per-driver table.
- [ ] **Step 2: Run, expect FAIL**: `cd frontend && npx vitest run src/pages/DashboardPage.test.tsx src/pages/DriverDashboardPage.test.tsx`
- [ ] **Step 3: Implement** the components and pages.
- [ ] **Step 4: Run all frontend checks, expect PASS**: `npx vitest run && npm run lint && npm run build`
- [ ] **Step 5: Commit** `feat(frontend): dispatcher and driver dashboards`
