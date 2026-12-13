# Plan 5: Cross-Track Features Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the three spec features that span both tracks and were left out of A1–A3 and B1–B3: fleet summary, truck suggestion, and the ride reset after a simulator restart.

**Architecture:** All three live in `fleet-service`. The summary counts from fleet's own tables. The suggestion asks `tracking-service` to order free trucks by distance. The reset listens for `simulator.started`. Only the suggestion touches the frontend.

**Tech Stack:** Spring Web, Spring Data JPA, Spring AMQP, `RestClient`, React, TanStack Query, MUI.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md` sections 3, 7.1, 8.4, 8.5, 9.1.

**Depends on:** PRs #1–#6 merged (done).

## Global Constraints

All of `2026-12-13-00-foundation.md`, "Global Constraints" and "Conventions". In addition:

- No contract changes: `FleetSummaryResponse`, `SuggestedVehicleResponse`, `NearestVehiclesRequest`, `NearestVehicleResponse`, `SimulatorStartedEvent`, `Queues.FLEET_SIMULATOR_STARTED` already exist in `contracts/` and `frontend/src/contracts/`.
- Security needs no change: `/api/fleet/**` and `/api/rides/**` already require `DISPATCHER` in `fleet-service` `SecurityConfig`.
- A truck or driver is free when it is not on an `IN_PROGRESS` ride (`Availability`).
- Tasks 1–3 run in parallel. Each touches only the files listed under it.

## Review Focus

- The map page replaces the whole map with an error if the summary fails, so the summary must answer for an empty fleet too (all zeros). Test in Task 1.
- Tracking down while the dispatcher opens Assign: suggestions fail with 502, but the dialog still lets them assign by hand. Tests in Task 2.
- No free trucks: the suggestion is an empty list, and tracking is not called. Test in Task 2.
- `simulator.started` arriving twice, or with no rides in progress: no error, no change. Test in Task 3.
- A ride reset after the restart can be started again by its driver. Test in Task 3.

---

### Task 1: Fleet summary

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/summary/FleetSummaryService.java`, `FleetSummaryController.java`
- Modify: `fleet-service/src/main/java/com/livetracking/fleet/ride/RideRepository.java` (add `long countByStatus(RideStatus status)`)
- Test: `fleet-service/src/test/java/com/livetracking/fleet/summary/FleetSummaryServiceTest.java`, `FleetSummaryControllerTest.java`

**Interfaces:**
- Consumes: `VehicleRepository`, `DriverRepository`, `RideRepository`, `Availability`.
- Produces: `FleetSummaryResponse FleetSummaryService.summary()`; `GET /api/fleet/summary` returning 200. `vehiclesFree` = `vehiclesTotal` minus busy vehicles that still exist; same for drivers.

- [ ] **Step 1: Write the failing tests.** `FleetSummaryServiceTest` (`@SpringBootTest`, Testcontainers Postgres, `seed.enabled=false`, `@MockitoBean RabbitTemplate`):

```java
@Test void countsAnEmptyFleetAsZeros()          // all seven fields 0
@Test void countsTrucksDriversAndRidesByStatus() // 3 vehicles, 2 drivers, rides: 2 PLANNED, 1 IN_PROGRESS (vehicle A, driver X), 1 COMPLETED
                                                 // -> 3/2 vehicles free, 2/1 drivers free, 2/1/1 rides
```

`FleetSummaryControllerTest` (`@WebMvcTest`, mocked service, `jwt()`): dispatcher gets 200 with all seven JSON fields; driver gets 403.

- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest='FleetSummary*Test'`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): fleet summary endpoint`.

### Task 2: Truck suggestion

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/tracking/TrackingClient.java`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/ride/SuggestionService.java`, `RideSuggestionController.java`
- Modify: `frontend/src/features/rides/ridesApi.ts` (add `useSuggestedVehicles`), `frontend/src/features/rides/AssignDialog.tsx`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/tracking/TrackingClientTest.java`, `fleet-service/src/test/java/com/livetracking/fleet/ride/SuggestionServiceTest.java`, `RideSuggestionControllerTest.java`, `frontend/src/features/rides/AssignDialog.test.tsx`

**Interfaces:**
- Consumes: `services.tracking-url`, `InternalPaths.VEHICLES_NEAREST`, `RideService.require`, `VehicleRepository`, `Availability`.
- Produces:
  - `TrackingClient` (`RestClient`, same pattern as `AuthClient`): `List<NearestVehicleResponse> nearest(double lat, double lon, List<UUID> vehicleIds)`. Connection failure, 5xx or empty body: `UpstreamException("The tracking service could not be reached.")`.
  - `List<SuggestedVehicleResponse> SuggestionService.suggest(UUID rideId)`: free vehicles, ordered by `nearest` from the ride's origin; `distanceM` from tracking, null when unknown; trucks tracking does not return are appended last with null distance. No free trucks: empty list without calling tracking.
  - `GET /api/rides/{id}/suggested-vehicles` (200). Unknown ride: 404 `Ride not found.`
  - `useSuggestedVehicles(rideId: string | null)`: query key `['rides', rideId, 'suggested-vehicles']`, enabled only with an id.
  - `AssignDialog`: above the Truck select, a "Suggested trucks" list of up to 3, each showing plate and distance (`1.2 km`, or `Position unknown` when null); clicking one selects it in the Truck select. While loading: `Finding nearby trucks…`. On error: an info alert `Suggestions are unavailable. You can still pick a truck.` and the selects work. Empty list: `No free trucks.`

- [ ] **Step 1: Write the failing tests.**

```java
// TrackingClientTest (@RestClientTest, MockRestServiceServer)
@Test void postsThePointAndIdsAndReturnsTheOrder()   // POST {tracking-url}/internal/vehicles/nearest, body lat/lon/vehicleIds
@Test void turnsA500IntoAnUpstreamError()
// SuggestionServiceTest (Mockito)
@Test void ordersFreeTrucksByDistanceFromTheOrigin()
@Test void leavesOutBusyTrucks()                     // busy id never sent to tracking
@Test void appendsTrucksTrackingDidNotReturn()       // distanceM null, last
@Test void returnsNothingWithoutCallingTrackingWhenNoTruckIsFree()
@Test void unknownRideIsNotFound()
// RideSuggestionControllerTest (@WebMvcTest): dispatcher 200 with plate/model/distanceM; UpstreamException -> 502 with message; driver 403
```

```tsx
// AssignDialog.test.tsx
it('lists suggested trucks nearest first with their distance')  // '1.2 km'
it('selects a suggested truck in the Truck field')
it('shows Position unknown for a truck without a distance')
it('still allows assigning when suggestions fail')              // 502 -> info alert, Assign works
```

- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest='TrackingClientTest,Suggestion*Test,RideSuggestion*Test'` and `npm test` in `frontend/`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run both again, plus `npm run build`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): suggest nearest free trucks` and `feat(frontend): suggested trucks in assign dialog`.

### Task 3: Reset rides when the simulator restarts

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/ride/RideResetService.java`, `SimulatorStartedListener.java`
- Modify: `fleet-service/src/main/java/com/livetracking/fleet/messaging/FleetQueues.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/ride/RideResetServiceTest.java`, `SimulatorStartedListenerIT.java`

**Interfaces:**
- Consumes: `Queues.FLEET_SIMULATOR_STARTED`, `Events.SIMULATOR_STARTED`, `SimulatorStartedEvent`, `RideRepository.findByStatus`, `Ride.resetToPlanned()`.
- Produces: a durable queue `fleet.simulator.started` bound with key `simulator.started`. `int RideResetService.resetInProgressRides()` resets every `IN_PROGRESS` ride in one transaction and returns how many; logs the count. `SimulatorStartedListener` calls it.

- [ ] **Step 1: Write the failing tests.**

```java
// RideResetServiceTest (@SpringBootTest, Testcontainers Postgres)
@Test void resetsEveryRideInProgressToPlanned()   // 2 IN_PROGRESS -> PLANNED, startedAt null; returns 2
@Test void leavesPlannedAndCompletedRidesAlone()
@Test void doesNothingWhenNoRideIsInProgress()    // returns 0
@Test void aResetRideCanBeStartedAgain()          // DriverRideService.start succeeds afterwards
// SimulatorStartedListenerIT (Testcontainers Postgres + RabbitMQ, Awaitility)
@Test void resetsRidesWhenTheSimulatorStarts()    // publish SimulatorStartedEvent on "simulator.started" -> within 5 s PLANNED
@Test void aSecondAnnouncementChangesNothing()
```

- [ ] **Step 2:** Run `mvn -pl fleet-service -am verify -Dtest=RideResetServiceTest -Dit.test=SimulatorStartedListenerIT -Dsurefire.failIfNoSpecifiedTests=false`. Expected: FAIL. (Failsafe runs `*IT` classes and takes `-Dit.test`, not `-Dtest`.)
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): reset rides when the simulator restarts`.

### Task 4: Integrate and check on the running stack

- [ ] **Step 1:** Merge the three task branches; remove the obsolete `SIMULATOR_VEHICLE_SOURCE` from `docker-compose.yml` and `.env.example` (B1 always loads trucks from fleet-service); point Plan 4's last section at this plan.
- [ ] **Step 2:** Run `mvn verify` and, in `frontend/`, `npm test && npm run build && npm run lint`. Expected: all pass.
- [ ] **Step 3:** With the stack running: `GET /api/fleet/summary` as dispatcher returns 5/5 trucks and 3/3 drivers free; the map page shows the map; `GET /api/rides/{id}/suggested-vehicles` lists 5 trucks nearest first; restarting `gps-simulator` during a ride returns it to `PLANNED` and the driver can start it again.
