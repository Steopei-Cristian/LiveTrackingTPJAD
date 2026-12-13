# Truck tracking app: design

Date: 2026-12-13
Status: approved in brainstorming, pending written review

## 1. Purpose

A school project that demonstrates a microservices architecture. Dispatchers
manage a fleet and watch every truck live on a map; drivers see and start their
own rides. GPS data is simulated. Everything runs in Docker Compose.

Success means: all containers start with one `docker compose up`, a dispatcher
can create and assign a ride, a driver can start it, and both see the truck move
on the map until the ride completes.

## 2. Stack

| Concern | Choice |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Web (REST) |
| Gateway | Spring Cloud Gateway |
| Real time | Spring WebSocket with STOMP |
| Messaging | RabbitMQ |
| Data access | Spring Data JPA + Hibernate |
| Database | PostgreSQL + PostGIS |
| Auth | Spring Security + JWT (RSA-signed) |
| Frontend | React + TypeScript, Vite, React Router, MUI, TanStack Query |
| Map | Mapbox GL via `react-map-gl`; Mapbox Directions and Geocoding APIs |
| Live client | `@stomp/stompjs` |
| Tests | JUnit 5, Mockito, Spring test slices, Testcontainers, Vitest |

## 3. Features

Both roles log in. The JWT carries the role.

**Dispatcher**

- Vehicles, drivers and rides: create, read, update, delete.
- Assign a truck and a driver to a ride.
- Get suggested trucks for a ride: free trucks ordered by distance to the origin.
- Fleet summary: trucks and drivers free or busy, rides per status.
- Live map of all trucks.
- Camera lock: selecting a truck makes the map follow it until the map is dragged.

**Driver**

- View the current ride and press Start.
- View own ride history, including the driven path.
- Live map of own truck only.

**Out of scope**

- Changing a truck's direction or destination while it drives.
- Accepting or cancelling a ride.
- Self-registration, refresh tokens, password reset.
- Service discovery, multiple instances of a service.
- Simulating the drive from a truck's parked position to a ride's origin.

## 4. Architecture

### 4.1 Containers

| Container | Responsibility | Data |
|---|---|---|
| `gateway` | Routes `/api/**` and `/ws`, CORS, verifies the JWT. The only backend port published to the host. | none |
| `auth-service` | Login, issues JWTs, creates and deletes user accounts. | `auth_db` |
| `fleet-service` | Vehicles, drivers, rides, assignment, fleet summary, truck suggestion, route lookup. | `fleet_db` |
| `gps-simulator` | Holds every truck's position in memory and publishes one position per truck per second. | none |
| `tracking-service` | Stores positions, pushes them over WebSocket, answers nearest-truck queries. | `tracking_db` (PostGIS) |
| `frontend` | The React build served by nginx. | none |
| `rabbitmq` | Message broker. | — |
| `postgres` | One PostgreSQL + PostGIS container holding three databases, each with its own user and password. | — |

No service reads or writes another service's database. References across
databases are plain id values, not foreign keys.

Services find each other through Docker Compose DNS names
(`http://fleet-service:8082`). There is no service registry. Each service keeps
its own port inside and outside Docker: gateway 8080, auth 8081, fleet 8082,
tracking 8083, simulator 8084.

The event payloads, API bodies and seed data are Java records in a shared
`contracts` Maven module that every service depends on. The frontend mirrors
them in `frontend/src/contracts/`.

### 4.2 Communication

- Frontend → gateway: REST and WebSocket. The frontend talks to nothing else.
- Gateway → services: HTTP, and a WebSocket proxy to `tracking-service`.
- Service → service, synchronous: HTTP on `/internal/**` paths. The gateway does
  not route `/internal/**`, so these are reachable only inside the Compose
  network.
- Service → service, asynchronous: RabbitMQ events (section 6).

### 4.3 Authentication and authorization

- `auth-service` signs JWTs with an RSA private key. Claims: `sub` (user id),
  `role` (`DISPATCHER` or `DRIVER`), `exp`.
- The gateway, `fleet-service` and `tracking-service` verify tokens with the
  public key. None of them calls `auth-service` per request.
- The first dispatcher account is seeded. Dispatchers create driver accounts by
  creating drivers.
- WebSocket: the browser cannot set an `Authorization` header on the handshake,
  so the client sends the token in the STOMP CONNECT frame. A
  `ChannelInterceptor` in `tracking-service` verifies it on CONNECT and checks
  the destination on SUBSCRIBE:
  - `DISPATCHER` may subscribe to `/topic/positions`.
  - `DRIVER` may subscribe only to `/topic/drivers/{own user id}`.

## 5. Data model

### 5.1 `auth_db`

`users`: `id` (UUID), `email` (unique), `password_hash`, `role`, `created_at`.

### 5.2 `fleet_db`

`vehicles`: `id`, `plate` (unique), `model`, `depot_lat`, `depot_lon`.

`drivers`: `id`, `user_id` (unique; the auth user id), `name`, `phone`,
`licence_no`.

`rides`: `id`, `origin_lat`, `origin_lon`, `origin_label`, `destination_lat`,
`destination_lon`, `destination_label`, `route` (the points of the Mapbox
Directions route, as a JSON array of lat/lon pairs), `distance_m`, `duration_s`, `status`, `vehicle_id` (nullable),
`driver_id` (nullable), `created_at`, `started_at`, `completed_at`.

`status` is one of `PLANNED`, `IN_PROGRESS`, `COMPLETED`.

Whether a truck or driver is free is not stored. It is derived: free means not
on an `IN_PROGRESS` ride.

### 5.3 `tracking_db`

`vehicle_positions`: one row per truck, overwritten on every position.
`vehicle_id` (primary key), `location` (PostGIS `geography(Point, 4326)`, GiST
index), `heading`, `speed_kmh`, `ride_id` (nullable), `driver_id` (nullable),
`recorded_at`.

`ride_points`: one row per position received while a truck is on a ride. `id`,
`ride_id`, `vehicle_id`, `location`, `heading`, `speed_kmh`, `recorded_at`.
Index on (`ride_id`, `recorded_at`).

`tracked_rides`: one row per ride that has started. `ride_id` (primary key),
`vehicle_id`, `driver_id`, `started_at`, `completed_at` (nullable). Written on
`ride.started`, completed on `ride.completed`.

`driver_id` in this database is always the auth user id.

Positions of idle trucks update `vehicle_positions` only, so parked trucks do
not grow the history table.

## 6. Events

All events go through one RabbitMQ topic exchange. Each consuming service has
its own queue per event type.

| Routing key | Publisher | Consumers | Payload |
|---|---|---|---|
| `vehicle.created` | fleet | simulator | vehicle id, depot lat/lon |
| `vehicle.deleted` | fleet | simulator, tracking | vehicle id |
| `ride.started` | fleet | simulator, tracking | ride id, vehicle id, driver user id, route geometry, duration |
| `gps.position` | simulator | tracking | vehicle id, lat, lon, heading, speed, timestamp; ride id and driver user id when on a ride |
| `ride.completed` | simulator | fleet, tracking | ride id |
| `simulator.started` | simulator | fleet, tracking | start time |

- The driver id in events is the auth user id, so `tracking-service` can match
  it to the JWT `sub` without a lookup.
- Queues for ride, vehicle and simulator events are durable. Consumers are
  idempotent: a repeated `ride.completed` or `ride.started` changes nothing.
- `gps.position` messages are not durable. Losing one is acceptable; the next
  arrives a second later.
- On `vehicle.deleted`, `tracking-service` removes that truck's
  `vehicle_positions` row.

## 7. APIs

### 7.1 Public, through the gateway

| Endpoint | Role | Behaviour |
|---|---|---|
| `POST /api/auth/login` | anyone | Email and password in; JWT, user id and role out. |
| `GET/POST /api/vehicles`, `GET/PUT/DELETE /api/vehicles/{id}` | dispatcher | Vehicle CRUD. |
| `GET/POST /api/drivers`, `GET/PUT/DELETE /api/drivers/{id}` | dispatcher | Driver CRUD. Create takes email and initial password as well. |
| `GET/POST /api/rides`, `GET/PUT/DELETE /api/rides/{id}` | dispatcher | Ride CRUD. List accepts a `status` filter. |
| `PUT /api/rides/{id}/assignment` | dispatcher | Sets `vehicleId` and `driverId`. |
| `GET /api/rides/{id}/suggested-vehicles` | dispatcher | Free trucks, nearest to the ride's origin first, with distance. |
| `GET /api/fleet/summary` | dispatcher | Counts of trucks and drivers free or busy, and rides per status. |
| `GET /api/rides/current` | driver | Own `IN_PROGRESS` ride; if none, own earliest `PLANNED` ride; 404 if none. |
| `POST /api/rides/{id}/start` | driver | `PLANNED` → `IN_PROGRESS`. |
| `GET /api/rides/history` | driver | Own `COMPLETED` rides, newest first. |
| `GET /api/tracking/rides/{id}/track` | both | Driven path of a ride as a list of points, oldest first. A driver may read only rides where `tracked_rides.driver_id` is their user id. |
| `/ws` | both | STOMP over WebSocket. |

### 7.2 Internal, not routed by the gateway

| Endpoint | Caller → owner | Behaviour |
|---|---|---|
| `POST /internal/users` | fleet → auth | Creates a driver login; returns the user id. |
| `DELETE /internal/users/{id}` | fleet → auth | Removes a login. |
| `GET /internal/vehicles` | simulator → fleet | All trucks with depot positions. |
| `POST /internal/vehicles/nearest` | fleet → tracking | Takes a point and a list of vehicle ids; returns them ordered by distance. |

### 7.3 Live channel

Position message sent to `/topic/positions` and, when the truck is on a ride, to
`/topic/drivers/{driver user id}`:

```json
{
  "vehicleId": "…",
  "rideId": "…",
  "lat": 46.7712,
  "lon": 23.6236,
  "heading": 274,
  "speedKmh": 62,
  "recordedAt": "2026-12-13T14:02:11Z"
}
```

`rideId` is `null` for an idle truck.

### 7.4 Errors

Every service returns errors as `{ "status": 409, "message": "…" }`.

- 400: validation failure.
- 401: missing or invalid token. 403: wrong role or not the owner.
- 404: record not found.
- 409: a business rule was broken (section 8.2).
- 502: Mapbox Directions or another service could not be reached.

## 8. Behaviour

### 8.1 Ride lifecycle

1. The dispatcher creates a ride with an origin and a destination.
   `fleet-service` calls Mapbox Directions, stores the route, distance and
   duration, and saves the ride as `PLANNED`. If Directions fails, the ride is
   not created.
2. The dispatcher assigns a truck and a driver, optionally from the suggested
   list.
3. The driver presses Start. The ride becomes `IN_PROGRESS` and
   `ride.started` is published.
4. The simulator moves the truck to the route's first point and drives it along
   the route. Its positions now carry the ride id and driver user id.
5. `tracking-service` records the ride in `tracked_rides` on `ride.started`. For
   each position it updates `vehicle_positions`, appends to `ride_points`, and
   pushes the position to the two topics.
6. When the truck reaches the end of the route, the simulator publishes
   `ride.completed`. `fleet-service` sets the ride to `COMPLETED` and
   `tracking-service` sets `completed_at`. The truck
   stays parked at the destination and keeps reporting that position.

### 8.2 Rules

- A ride can be edited, reassigned or deleted only while `PLANNED`.
- Changing a planned ride's origin or destination refetches the route.
- Start is refused with 409 if the ride has no truck or no driver, or if either
  is already on another `IN_PROGRESS` ride.
- Only the assigned driver can start a ride.
- A truck or driver on an `IN_PROGRESS` ride cannot be deleted.
- Deleting a truck or driver clears it from any `PLANNED` ride it was assigned
  to.
- Deleting a driver also deletes the login through `DELETE /internal/users/{id}`.
- Creating a driver calls auth first, then saves the driver. If the save fails,
  the login is deleted again.

### 8.3 Simulator

- In Compose it starts only after `fleet-service` and `tracking-service` are
  healthy, so their queues exist.
- On startup it loads all trucks from `GET /internal/vehicles`, retrying until
  `fleet-service` answers, then publishes `simulator.started`. Every truck
  starts parked at its depot.
- It adds and removes trucks on `vehicle.created` and `vehicle.deleted`.
- A scheduled task runs every second and publishes one `gps.position` per
  truck. A parked truck reports its parked position with speed 0.
- A truck on a ride advances along the route geometry at the speed implied by
  the route's distance and duration, multiplied by a configurable speed-up
  factor so a demo ride finishes in minutes. Heading is the bearing of the
  current route segment.
- State is in memory only. A restart loses it.

### 8.4 Simulator restart

On `simulator.started`:

- `fleet-service` sets every `IN_PROGRESS` ride back to `PLANNED` and clears
  `started_at`.
- `tracking-service` deletes every `tracked_rides` row with no `completed_at`,
  together with that ride's `ride_points`.

The driver then presses Start again and the ride replays from its origin.

### 8.5 Truck suggestion

`fleet-service` collects the ids of free trucks, sends them with the ride's
origin to `POST /internal/vehicles/nearest`, and returns the ordered result.
`tracking-service` answers with a PostGIS distance ordering over
`vehicle_positions`. A truck with no position yet is listed last.

### 8.6 Known limitations

- A truck jumps from where it is parked to the ride's origin when the ride
  starts.
- `tracking-service` both stores and pushes positions. Running several instances
  would need every instance to receive every position.
- A simulator restart discards the progress of rides that were under way.

## 9. Frontend

### 9.1 Routes

| Route | Role | Content |
|---|---|---|
| `/login` | anyone | Email and password. Redirects to `/map` or `/ride` by role. |
| `/map` | dispatcher | Full map with all trucks. Markers are rotated to heading and coloured free or on ride. Side panel with fleet summary and truck list. Selecting a truck shows its details and ride route and locks the camera on it; dragging the map or pressing unlock releases it. |
| `/rides` | dispatcher | Table with status filter. Create and edit form with origin and destination picked on the map or by address search. Assignment dialog listing suggested trucks. |
| `/vehicles` | dispatcher | Table and form; the depot is picked on the map. |
| `/drivers` | dispatcher | Table and form. |
| `/ride` | driver | Current ride: route, own truck live, Start button. Empty state when no ride is assigned. |
| `/history` | driver | Completed rides; opening one shows the driven path. |

A route of the other role redirects to the user's home route.

### 9.2 State

- The token is kept in `localStorage`. A 401 clears it and returns to `/login`.
- REST data goes through TanStack Query.
- Live positions go into a small store outside the query cache, keyed by vehicle
  id, so a position tick redraws markers without re-rendering tables.
- The STOMP client reconnects automatically. While disconnected the map shows a
  reconnecting indicator. A truck with no position for 10 seconds is greyed out.

## 10. Deployment

- One `docker-compose.yml` starts all eight containers.
- A root Maven parent builds the `contracts` module and one module per service.
  All service images come from one parameterised Dockerfile,
  `docker/service.Dockerfile`. The frontend image builds with Vite and serves
  through nginx.
- A one-shot `keygen` container creates the JWT key pair in `secrets/` on first
  start. The folder is mounted read-only into the services and is not committed.
- Health checks and `depends_on` conditions order startup: Postgres and
  RabbitMQ first, then services, then the gateway.
- A Postgres init script creates the three databases and users. Each service
  manages its own schema with Flyway migrations.
- `.env` (from `.env.example`) holds the Mapbox token and the database and
  RabbitMQ passwords; all but the token have development defaults. The Mapbox token is used by the frontend for the map and
  geocoding and by `fleet-service` for Directions.
- Seed data: 1 dispatcher, 3 drivers, 5 trucks with depots in one city.

Repository layout:

```
pom.xml
contracts/
gateway/
auth-service/
fleet-service/
tracking-service/
gps-simulator/
frontend/
docker/
docker-compose.yml
.env.example
docs/
```

## 11. Testing

- **Unit (JUnit 5 + Mockito):** ride state rules, truck suggestion ordering,
  simulator movement along a route, JWT issue and verification, WebSocket
  subscription authorization.
- **Web slice (`@WebMvcTest`):** each controller's access per role and its error
  responses.
- **Integration (Testcontainers):** the nearest-truck query against real
  PostGIS; the event listeners in `fleet-service` and `tracking-service`
  against real RabbitMQ, including the `simulator.started` reset.
- **Frontend (Vitest + React Testing Library):** login and role-based routing.
- **Demo run:** with seed data, log in as dispatcher, create and assign a ride,
  log in as driver, start it, and watch it complete on both maps.
