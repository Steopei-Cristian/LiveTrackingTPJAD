# Live Tracking

Live map of simulated trucks: Spring Boot microservices, a React + Mapbox frontend, RabbitMQ and
PostgreSQL + PostGIS, all in Docker Compose.

- Design: [docs/superpowers/specs/2026-12-13-truck-tracking-design.md](docs/superpowers/specs/2026-12-13-truck-tracking-design.md)
- Plans: [docs/superpowers/plans/](docs/superpowers/plans/), starting with `00-foundation.md` for the baseline and ownership rules

## Run everything

You need Docker and a Mapbox public token (`pk.…`, free account at mapbox.com). The token is
used by the map and by fleet-service to fetch road routes when a ride is created.

```bash
cp .env.example .env        # then put your Mapbox public token in MAPBOX_TOKEN
./scripts/start.sh
```

`scripts/start.sh` starts Colima if it is installed but stopped, checks `.env`, then runs
`docker compose up --build -d --wait`, which returns once every service reports healthy. Pass
`--no-build` to reuse the images already built. Stop with `docker compose down`.

To run every test suite (Maven, Vitest, Playwright end to end): `./scripts/test-all.sh` (`--skip-e2e`
leaves out the browser tests; install them once with `npm --prefix e2e ci` and
`npx --prefix e2e playwright install chromium`). To regenerate the API reference in `docs/api`:
`./scripts/build-docs.sh`.

| What | Where |
|---|---|
| App | http://localhost:3000 |
| API gateway | http://localhost:8080 |
| RabbitMQ console | http://localhost:15672 (user and password from `.env`) |
| Postgres | localhost:5432 |

The first start creates the JWT key pair in `secrets/` and the three databases. To start again from
empty databases: `docker compose down -v`.

### Logins

The seed accounts are created on first start. Their development passwords are in
[`contracts/src/main/resources/seed/users.json`](contracts/src/main/resources/seed/users.json).

| Email | Role | Driver |
|---|---|---|
| `dispatcher@livetracking.test` | Dispatcher | |
| `driver1@livetracking.test` | Driver | Andrei Pop |
| `driver2@livetracking.test` | Driver | Maria Ionescu |
| `driver3@livetracking.test` | Driver | Vlad Mureșan |

The seed fleet has five trucks, `CJ-01-TRK` to `CJ-05-TRK`, which drive around Cluj-Napoca from the
moment the simulator starts.

## Demo

These steps were checked end to end on the merged `main`.

1. Log in as the dispatcher. The map shows the five trucks moving and the fleet summary.
2. Under **Vehicles** and **Drivers**, add, edit and delete records. A new driver gets a login.
3. Under **Rides**, create a ride: set the origin and destination by searching an address or
   clicking the map. The road route comes from Mapbox.
4. Assign the ride. **Suggested trucks** lists free trucks, nearest to the start first. Pick one and
   a driver.
5. Log in as that driver (another browser or a private window). **Current ride** shows the route;
   press **Start ride**.
6. The truck drives the route at 10× real speed. The dispatcher sees every truck; the driver sees
   only their own. At the end the ride is completed and the truck stays parked there.
7. The driver's **History** lists the ride and draws the path that was driven.

Things to try:

- Stop the simulator (`docker compose stop gps-simulator`): after 10 seconds the trucks turn grey
  and are marked stale. Start it again and they move.
- Stop tracking-service: the map shows "Reconnecting…" and returns to "Live" by itself when it is
  back.
- Restart the simulator during a ride: rides in progress go back to planned and their partial paths
  are deleted. Completed rides keep their history.

### Checked

- Backend: `mvn verify`, 167 tests pass. Frontend: `npm test` (62 tests), `npm run build` and
  `npm run lint` pass.
- Missing or invalid token: JSON 401. Wrong role, or a driver reading another driver's ride: JSON
  403. `/internal/**` is not reachable through the gateway.
- On the live channel a driver may subscribe only to their own topic; the all-trucks topic is for
  dispatchers.

### Known limitations

- `postgis/postgis:16-3.4` is built for amd64 only, so on Apple Silicon it runs emulated and the
  first start is slow.
- Creating a ride needs a valid Mapbox token; without one the route lookup fails.
- Restarting the simulator drops rides in progress back to planned, by design.

## Layout

| Folder | What | Port |
|---|---|---|
| `contracts/` | Shared Java types: events, API bodies, seed data | |
| `gateway/` | Spring Cloud Gateway | 8080 |
| `auth-service/` | Logins and tokens | 8081 |
| `fleet-service/` | Vehicles, drivers, rides | 8082 |
| `tracking-service/` | Positions, WebSocket | 8083 |
| `gps-simulator/` | Simulated trucks | 8084 |
| `frontend/` | React app; `src/contracts/` mirrors `contracts/` | 3000 (5173 in dev) |

## Develop

Both tracks start from the foundation commit on `main`. Track A follows A1 → A2
→ A3; Track B can start B1 and B2 in parallel, then B3. The plans define file
ownership and shared-contract coordination.

| Track A | Track B |
|---|---|
| [A1: Auth, gateway, login](docs/superpowers/plans/2026-12-13-a1-auth-gateway-login.md) | [B1: GPS simulator](docs/superpowers/plans/2026-12-13-b1-gps-simulator.md) |
| [A2: Vehicles and drivers](docs/superpowers/plans/2026-12-13-a2-vehicles-drivers.md) | [B2: Tracking service](docs/superpowers/plans/2026-12-13-b2-tracking-service.md) |
| [A3: Rides](docs/superpowers/plans/2026-12-13-a3-rides.md) | [B3: Live maps and history](docs/superpowers/plans/2026-12-13-b3-live-map-history.md) |

Both tracks are merged. [Plan 5: Cross-track features](docs/superpowers/plans/2026-12-13-05-cross-features.md) added the features that needed both, and the acceptance checks of [Plan 4: Merge, integrate, and demonstrate the full app](docs/superpowers/plans/2026-12-13-04-integration-and-demo.md) pass (see [Demo](#demo)).

Backend, from the repository root (Java 21, Maven):

```bash
mvn verify                                   # build and test everything
mvn -pl fleet-service -am verify             # one service and what it depends on
docker compose up -d postgres rabbitmq keygen
mvn -pl fleet-service -am spring-boot:run    # run one service against them
```

Tests that need Postgres or RabbitMQ start them with Testcontainers, so Docker must be running.
With Colima, point Testcontainers at its socket first:

```bash
export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

Frontend:

```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev     # http://localhost:5173
npm test
```
