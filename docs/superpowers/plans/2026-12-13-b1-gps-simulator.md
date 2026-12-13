# Track B, Plan 1: GPS Simulator Implementation Plan

**Goal:** The simulator loads the fleet, responds to vehicle and ride events,
publishes one GPS position per truck each second, and completes rides when a
truck reaches its destination.

**Architecture:** `gps-simulator` owns only in-memory movement state. Fleet
changes and ride starts arrive through RabbitMQ; the initial fleet snapshot
comes from `GET /internal/vehicles`. Positions and lifecycle events use the
shared `contracts` module and `trucks.events` exchange.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md`
sections 4, 6, 8.1, 8.3, 8.4 and 10.

**Depends on:** foundation plan. Can proceed in parallel with B2. Uses the
contract types already in `contracts/`; any contract change follows the
agreement process in plan 00.

## Fixed interfaces

- Consumes durable queues `simulator.vehicle.created`,
  `simulator.vehicle.deleted`, and `simulator.ride.started`, bound to their
  matching `Events` routing keys.
- `GET /internal/vehicles` returns `List<InternalVehicleResponse>` with
  `vehicleId`, `depotLat`, `depotLon`.
- Publishes `SimulatorStartedEvent(startedAt)` when its initial fleet snapshot
  has loaded; publishes `GpsPositionEvent` on `gps.position` every configured
  tick; publishes `RideCompletedEvent` on `ride.completed` exactly once per
  ride arrival.
- A running truck has one route, current route progress, vehicle id, ride id,
  and driver user id. It starts at the route's first point, reaches the last
  point after `durationS / speed-factor`, and then remains parked there with
  speed 0 and `rideId`/`driverUserId` null.
- A repeated `ride.started` for the same ride is a no-op. If a truck is already
  moving on a different ride, ignore and log the conflicting event rather than
  replacing the active run.
- Heading is degrees clockwise from north for the active segment. Idle trucks
  report their depot/destination and speed 0.
- State is in memory. A restart reloads the fleet and starts parked; no ride is
  resumed from an old simulator state.

## Tasks

### Task 1: Fleet bootstrap and simulator state

Create a small state model and a fleet client using the configured
`services.fleet-url`. On startup, retry the fleet endpoint with bounded delay
until it succeeds, load every truck at its depot, then publish
`simulator.started`. Do not publish the event before the snapshot is ready.

Test the HTTP mapping, retry/initialization behavior, and that duplicate
bootstrap data does not create duplicate trucks.

### Task 2: Vehicle event handling

Declare/bind the two vehicle queues. A create event adds an idle truck at the
provided depot; a delete event removes it and any active simulation state.
Repeated deliveries are harmless.

Test add, delete, duplicate create, and delete of an unknown id.

### Task 3: Route movement and GPS publishing

Consume `RideStartedEvent`; replace that truck's state with a run beginning at
the first `LatLon` in `route`. On each `simulator.tick`, advance distance
proportionally to `distanceM / durationS * speed-factor`, interpolate between
route points, calculate segment heading, and publish one
`GpsPositionEvent` for each truck. Handle a one-point or non-positive-duration
route safely by arriving at the final point on the next tick.

Tests cover interpolation, heading, idle reporting, tick cadence, speed factor,
and not mutating the shared event route.

### Task 4: Ride completion and parking

When a run reaches the final point, publish one `RideCompletedEvent`, clear the
active ride/driver ids, and retain the final location as the parked position.
Subsequent ticks publish the parked truck with speed 0 and do not publish a
second completion. Implement the duplicate/conflicting-start rules above.

### Task 5: Integration check

With fleet and tracking healthy, start the simulator and confirm it publishes
`simulator.started`, emits an idle position for each seeded truck, accepts a
new vehicle, and processes a short ride through `ride.started` to
`ride.completed`. Verify the simulator health endpoint and configuration from
Compose. Run this with B2 available for the full event path.

## Acceptance

- A fresh simulator process loads the fleet before announcing startup.
- Each vehicle produces at most one position per tick.
- A ride completion is emitted once, and the truck remains parked at the
  route's final coordinate.
- No HTTP calls are made to any service except fleet's internal vehicle list.
