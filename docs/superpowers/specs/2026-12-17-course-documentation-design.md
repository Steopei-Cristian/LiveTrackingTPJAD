# Course documentation, commented sources and end-to-end tests — design

Date: 2026-12-17 · Branch: `course-documentation`

## Goal

Meet the TPJAD course's final-delivery requirements for LiveTracking. That means three deliverables:

1. A project document written like the thesis chapter that describes the implemented application.
2. Commented sources: every method documented in the code.
3. A demonstration of the main functionality through a test suite.

The document must also follow the course's minimal documentation requirements: <https://github.com/ioanbadarinza/Facultate-Public/blob/main/TPJAD/docs/cerinte-minimale.md>.

## Constraints from the course

- English only. 12 pt font. At least 3 pages and about 10 at most.
- The document opens with the students' names, their group and the title.
- No source code in the document.
- Methods are described through their prototypes: name, parameters, return value and the exceptions they throw. Descriptions refer to the parameters by name.
- State the context each component needs in order to work, and give usage examples.
- Where relevant, cover: the architecture, the inputs and the conditions they must meet, what the outputs mean, what each method does, and tests for the main functionality.

## Decisions

- Method-level descriptions live in **Javadoc and TSDoc comments** in the code. The document covers architecture and functionality, and points to the generated API docs for every prototype.
- The document is a **Claude Doc**, exported to .docx or PDF for submission.
- Left out on purpose: a section on alternatives that were considered, and a test-results section.

## Deliverable 1: the document (Claude Doc)

The cover gives the title "LiveTracking — Real-Time Truck Fleet Tracking with Microservices", the authors Steopei Cristian-Ioan and Negrea Antoniu-Ioan, group 244, the course TPJAD and the date.

| # | Section | Pages | Content |
|---|---|---|---|
| 1 | Introduction | ½ | What the app does, who it is for, and the two roles (dispatcher, driver). |
| 2 | Theory and technologies | 1½ | Microservices behind an API gateway; JWT signed with RS256; the RabbitMQ topic exchange and its events; STOMP over WebSocket; PostGIS geography (`ST_Distance`, `ST_Length(ST_MakeLine)`); Mapbox Directions and Geocoding. |
| 3 | Architecture | 1½ | A diagram of the 6 services, RabbitMQ, the 3 databases and Mapbox. A table giving each service's port, responsibility and data. The four kinds of communication: REST through the gateway, internal REST, events, and STOMP topics. |
| 4 | Inputs and outputs | 1½ | Inputs and their constraints: email format, password of at least 8 characters, latitude and longitude ranges, unique plate, an existing route, a ride that is planned and assigned before it starts. Outputs: the response models, live messages, and the error codes 400/401/403/404/409/502 with what triggers each. |
| 5 | Functionality and processing order | 2½ | The flows: login, ride lifecycle (create → assign → start → ticks → complete), live tracking, notifications and statistics. One sequence diagram, plus screenshots of each screen for both roles. |
| 6 | Implementation | 1 | The main objects in each service and the context they need to run (database, broker, `MAPBOX_TOKEN`). How exceptions map to HTTP errors. Where to find the generated Javadoc and TypeDoc for every prototype. |
| 7 | Directory structure, files and archives | ¾ | The repository tree. Important files: Flyway migrations, `contracts/.../seed/users.json`, `docker-compose.yml`, the gateway routes. Archives: each service's Spring Boot jar, the Docker images, and the main Maven and npm dependencies. |
| 8 | Running and usage examples | ¾ | Starting with `docker compose up`, the logins (pointing to the seed file, never pasting passwords), a step-by-step demo, how to run `./scripts/test-all.sh`, and what the end-to-end suite covers. |

Screenshots are taken from the running stack (the redesigned UI, with the existing demo data), for both roles.

## Deliverable 2: commented sources

### Java (all modules, main code only, not tests)

- **Classes and records.** Every class and record gets a Javadoc stating its responsibility and the context it needs. Examples: `RouteClient` needs `MAPBOX_TOKEN`, and listeners need RabbitMQ.
- **Constructors and methods.** Every one, including private ones, gets:
  - one sentence on what it does;
  - an `@param` for each parameter, by name and with its constraints;
  - an `@return` stating what the value means;
  - an `@throws` for each exception and when it is thrown.
- **Records** document their components with `@param`.
- **Enforcement.** `maven-javadoc-plugin` runs doclint so that a missing comment fails the build. `mvn javadoc:aggregate` builds one HTML site for all modules.

### TypeScript (`frontend/src`, not tests)

- Every exported function, hook, component and type gets TSDoc: its purpose, plus `@param`, `@returns` and `@throws` where they apply.
- Private helpers get a one-line comment.
- TypeDoc (a dev dependency) builds the HTML.

### Rules for both

- Comments describe behaviour; they do not restate the code.
- Inline comments only where the logic is not obvious. Examples: interpolating a position along the route, the PostGIS queries, and the step that deletes the new login again if saving the driver fails.
- `./scripts/build-docs.sh` builds both sites into `docs/api/` (`docs/api/java`, `docs/api/frontend`), and **the generated HTML is committed**.

## Deliverable 3: end-to-end suite and test runner

### `e2e/` — Playwright, its own package

The suite runs against the Docker stack at `http://localhost:3000`, which must be running with its Mapbox token. Logins come from the seed file.

- **`auth.spec.ts`**
  - The dispatcher logs in and lands on `/map`.
  - A driver logs in and lands on `/ride`.
  - A wrong password shows the error message.
  - A driver who opens a dispatcher page is redirected.
- **`fleet-admin.spec.ts`**
  - Add, edit and delete a vehicle, and do the same for a driver.
  - Plates and emails get a unique suffix for each run, and the test deletes whatever it created.
- **`ride-lifecycle.spec.ts`** — the main flow:
  1. The dispatcher searches two Cluj addresses, checks the preview, saves, and assigns the suggested truck to `driver3`.
  2. `driver3`, in a second browser context, sees the ride and presses Start.
  3. The dispatcher receives the "Ride started" toast.
  4. The driver's truck position changes on the live map.
  5. When "Ride completed" arrives, the dispatcher clicks it and sees the ride view with the driven path.
  6. The ride appears in the driver's history, and the completed count in the stats goes up.
  - The route is about 1–2 km, so roughly 15–30 s at the simulator's 10× speed.
- **Accepted side effect:** each run leaves one short completed ride for `driver3`.

### `./scripts/test-all.sh`

1. Checks that Docker is running, starts the stack with `docker compose up -d --wait` if it is not, and exports the Colima variables that Testcontainers needs (`DOCKER_HOST`, `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE`).
2. Runs, in order:
   1. `mvn verify` for all modules, integration tests included;
   2. `npm test` in `frontend/`;
   3. `npx playwright test` in `e2e/`.
3. Prints one pass or fail line per stage with its duration, and exits non-zero if any stage failed.
4. `--skip-e2e` leaves out the browser stage.

## Out of scope

- No behaviour changes to the app.
- The known follow-up, where the dispatcher's map and rides list do not refresh on a live notification, stays out of scope.

## Order of work

1. Commented sources (Java, then TypeScript), and the generated API docs.
2. The end-to-end suite and `test-all.sh`.
3. The Claude Doc. It is written last so that it can reference the finished API docs, the scripts and the screenshots.
