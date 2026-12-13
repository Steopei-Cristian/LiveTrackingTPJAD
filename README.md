# Live Tracking

Live map of simulated trucks: Spring Boot microservices, a React + Mapbox frontend, RabbitMQ and
PostgreSQL + PostGIS, all in Docker Compose.

- Design: [docs/superpowers/specs/2026-12-13-truck-tracking-design.md](docs/superpowers/specs/2026-12-13-truck-tracking-design.md)
- Plans: [docs/superpowers/plans/](docs/superpowers/plans/), starting with `00-foundation.md` for the baseline and ownership rules

## Run everything

```bash
cp .env.example .env        # then put your Mapbox public token in MAPBOX_TOKEN
docker compose up --build
```

| What | Where |
|---|---|
| App | http://localhost:3000 |
| API gateway | http://localhost:8080 |
| RabbitMQ console | http://localhost:15672 (user and password from `.env`) |
| Postgres | localhost:5432 |

The first start creates the JWT key pair in `secrets/` and the three databases. To start again from
empty databases: `docker compose down -v`.

Seed logins for local development are in `contracts/src/main/resources/seed/users.json`.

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

After both tracks land, build [Plan 5: Cross-track features](docs/superpowers/plans/2026-12-13-05-cross-features.md), then follow the acceptance tasks of [Plan 4: Merge, integrate, and demonstrate the full app](docs/superpowers/plans/2026-12-13-04-integration-and-demo.md).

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
