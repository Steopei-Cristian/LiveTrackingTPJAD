# Track B, Plan 2: Tracking Service Implementation Plan

**Goal:** Persist the latest truck positions and completed ride paths, order
available trucks by distance, and publish authorized live positions over STOMP.

**Architecture:** `tracking-service` consumes the shared RabbitMQ event
contracts, stores tracking data only in `tracking_db`/PostGIS, and exposes the
public track API, the internal nearest-vehicle API, and `/ws`.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md`
sections 4.2–4.3, 5.3, 6, 7.1–7.3, 8.3–8.5 and 10.

**Depends on:** foundation plan. Can proceed in parallel with B1. The public
track API uses `RideTrackResponse`/`TrackPoint`; STOMP uses `PositionMessage`
and `Topics`; no contract changes are needed for the planned behavior.

## Fixed interfaces and rules

- Flyway owns `tracking_db` schema. Enable PostGIS; `ddl-auto` remains
  `validate`.
- `vehicle_positions`: one row per vehicle, geography point with GiST index,
  heading, speed, nullable ride/driver-user ids, and recorded time.
- `ride_points`: append one point only when the incoming GPS message has a
  `rideId`; index by `(ride_id, recorded_at)`.
- `tracked_rides`: one row per started ride with vehicle id, driver **auth
  user** id, start time, nullable completion time.
- Durable queues: `tracking.gps.position`, `tracking.vehicle.deleted`,
  `tracking.ride.started`, `tracking.ride.completed`, and
  `tracking.simulator.started`, bound to the corresponding event keys.
- `POST /internal/vehicles/nearest` takes `NearestVehiclesRequest` and returns
  `List<NearestVehicleResponse>` in requested-id scope, nearest first. Missing
  position rows have `distanceM: null` and sort last. This route is internal
  and is not exposed by the gateway.
- `GET /api/tracking/rides/{id}/track` returns `RideTrackResponse` with points
  oldest first. A dispatcher may read any ride. A driver may read only a ride
  whose `tracked_rides.driver_id` equals JWT `sub`; return 403 for another
  driver's ride and 404 for an unknown ride.
- STOMP `/ws`: authenticate from bearer token in the CONNECT `Authorization`
  header. A dispatcher can subscribe to `/topic/positions`; a driver can
  subscribe only to `/topic/drivers/{their JWT sub}`. Reject invalid CONNECT
  with 401 and an unauthorized destination with 403. The browser does not send
  an Authorization header during the WebSocket handshake.
- Each GPS event updates `vehicle_positions`, adds a `ride_points` row only for
  a non-null ride id, and sends a `PositionMessage` to `/topic/positions` and,
  for an active ride, `/topic/drivers/{driverUserId}`.

## Tasks

### Task 1: Schema and PostGIS persistence

Add a Flyway migration for the three tables and indexes. Map geography points
with longitude as X and latitude as Y. Add repositories and a focused
`TrackingService` for upserting a latest position, appending a ride point,
starting/completing tracked rides, and deleting a vehicle's current position.

Cover mapping, coordinate order, the latest-position upsert, and history
ordering with repository tests against PostGIS Testcontainers.

### Task 2: Event consumers and lifecycle

Declare and bind all five tracking queues. Handle `ride.started` idempotently;
handle `ride.completed` by setting `completed_at` only once; ignore unknown
ride completion. On `vehicle.deleted`, remove its current position. On
`simulator.started`, delete every incomplete tracked ride and its ride points,
leaving completed tracks and current idle vehicle positions intact.

Test each listener with RabbitMQ Testcontainers and assert eventual database
state. Include duplicate deliveries and unknown ids.

### Task 3: GPS ingestion and live broadcast

For every `GpsPositionEvent`, update the current position. Append history only
when `rideId` is non-null, then broadcast the exact `PositionMessage` contract
to the global topic and active driver's topic. Keep persistence and message
serialization aligned with the Java/TypeScript contract fields.

Unit-test routing and payload mapping; cover idle positions, active positions,
and a GPS event arriving after the ride has been marked complete.

### Task 4: JWT and STOMP authorization

Add resource-server JWT validation using `jwt.public-key-location`, role
authorities `ROLE_DISPATCHER` and `ROLE_DRIVER`, and the documented
`ErrorResponse` shape. Configure the STOMP endpoint and inbound
`ChannelInterceptor`; authorize CONNECT and SUBSCRIBE using JWT claims and
destination. HTTP endpoints require the appropriate authenticated role.

Tests cover missing, malformed, expired, wrong-role, and wrong-owner access;
driver ids in topic checks must be the auth user id from `sub`.

### Task 5: Nearest and ride-track endpoints

Implement the internal PostGIS nearest query with a bounded list of requested
vehicle ids. Use geography distance so the result is in metres. Include
vehicles without a current row last with `distanceM: null`; preserve a stable
tie order. Implement the public track route and ownership rules above.

Test nearest ordering against real PostGIS data (including missing positions),
the internal route without JWT, dispatcher access, driver ownership, empty
history, and 404 behavior.

### Task 6: Integration check

With RabbitMQ, PostGIS, simulator and fleet available, start a ride and confirm
that the current position changes, driven points accumulate, both permitted
topics receive the documented payload, ride completion closes the tracked
ride, and the public track endpoint returns chronological points. Confirm the
gateway proxies `/api/tracking/**` and `/ws` without routing `/internal/**`.

## Acceptance

- No tracking code reads or writes `fleet_db` or another service database.
- Idle GPS updates never add ride history.
- Repeat lifecycle events do not duplicate or reopen completed tracking rows.
- Drivers cannot read another driver's history or subscribe to another
  driver's live destination.
