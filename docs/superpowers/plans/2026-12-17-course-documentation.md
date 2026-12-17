# Course documentation, commented sources and E2E suite — implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Document every Java and TypeScript method in the source and check that in the build. Generate and commit the API docs. Add a Playwright E2E suite and a single test runner. Write the course document as a Claude Doc.

**Architecture:**
- Javadoc completeness is enforced by `maven-javadoc-plugin` with doclint `all` and `show=private`, bound to `verify`.
- TSDoc completeness is enforced by TypeDoc's `notDocumented` validation, with warnings treated as errors.
- The E2E suite is a separate npm package in `e2e/` that drives the running Docker stack.
- `scripts/test-all.sh` runs Maven, then Vitest, then Playwright.

**Tech Stack:** Java 21, Maven, maven-javadoc-plugin; TypeScript, TypeDoc; Playwright; bash; Claude Docs connector.

**Spec:** `docs/superpowers/specs/2026-12-17-course-documentation-design.md`

## Global Constraints

- **Language and scope:** everything is in English. No behaviour changes to the app; comments, build configuration, tests and scripts only.
- **Java:** every class, record, enum (including its constants), constructor, method and field in `src/main/java` of all 6 modules gets Javadoc. Private members are included. Tests are excluded.
- **Java tags:** `@param` for every parameter (and for every record component), described by name with its constraints. `@return` says what the value means. `@throws` names each exception the method can throw, its own or one it passes on, and when.
- **Class-level Javadoc** states the class's responsibility and its operating context (database, RabbitMQ, `MAPBOX_TOKEN`, which role may call it).
- **TypeScript:** every exported function, hook, component, type and constant in `frontend/src` (excluding `*.test.*` and `src/test/**`) gets TSDoc, with `@param`, `@returns` and `@throws` where they apply. Non-exported helpers get a one-line comment.
- **Inline comments** only where the logic is not obvious. Comments describe behaviour and never restate the code.
- **Generated docs** go to `docs/api/java` and `docs/api/frontend`, and they are committed.
- **Secrets:** never paste seed passwords into docs or chat. E2E code reads them from `contracts/src/main/resources/seed/users.json`. Never commit `.env` or the Mapbox token.
- **Shared data:** E2E assigns rides to `driver3` (Vlad Mureșan). Each run may leave one completed ride. Fleet-admin entities use a per-run unique suffix and are deleted by the test.

## Review Focus

1. **Records and enum constants under doclint `missing`:** a record documented only with `@param` must pass, and enum constants need their own comments. Owned by Tasks 2–4. Their verify step runs the javadoc goal and must show 0 warnings.
2. **Spring-injected private final fields:** doclint with `show=private` flags them. Each needs a one-line comment. Covered by the same verify step.
3. **TypeDoc picking up test helpers or `main.tsx` side effects:** keep `src/test/**`, `*.test.*` and `main.tsx` out of the entry points. Owned by Task 1. Verified in Task 1 Step 4 by the reported entry list.
4. **Mapbox geocoding returning a different first result:** the E2E must pick the suggestion whose text contains the expected street, not the first option. Owned by Task 7.
5. **The live toast or completion arriving slowly:** E2E waits must allow 60 s for completion and 15 s for the toast, with no fixed sleeps. Owned by Task 7.
6. **`test-all.sh` when the stack is down or Colima is not running:** the script must start the stack, or exit with a clear message instead of hanging. Owned by Task 7 Step 6.

---

### Task 1: Build wiring for doc checks and generation

> As built: TypeDoc does not support TypeScript 7 (the frontend's compiler), so it runs from its own package `tools/typedoc` (TypeDoc 0.28 + TypeScript 6) with `frontend/typedoc.json`; `npm --prefix tools/typedoc run docs` replaces `npm --prefix frontend run docs` below. The E2E destination is Piața Mihai Viteazu, because Mapbox does not find "Iulius Mall Cluj".

**Files:**
- Modify: `pom.xml`: add `maven-javadoc-plugin` under `<build><plugins>`.
- Modify: `frontend/package.json`: add the `typedoc` devDependency and a script `"docs": "typedoc"`.
- Create: `frontend/typedoc.json`
- Create: `scripts/build-docs.sh`

**Interfaces:**
- Produces: `mvn -q verify -DskipTests` fails on any missing Javadoc.
- Produces: `npm --prefix frontend run docs` fails on any undocumented export, and writes to `docs/api/frontend`.
- Produces: `scripts/build-docs.sh` regenerates `docs/api/java` and `docs/api/frontend`.

- [ ] **Step 1: Add the javadoc plugin to the root `pom.xml`**

  Configuration:
  - `<show>private</show>`, `<doclint>all</doclint>`, `<failOnWarnings>true</failOnWarnings>`, `<quiet>true</quiet>`.
  - Execution `check-javadoc`: goal `javadoc`, phase `verify`.
  - Use the same configuration for `javadoc:aggregate`, which is plugin-level configuration.

- [ ] **Step 2: Verify the check fails today**

  Run: `mvn -q verify -DskipTests -pl gateway 2>&1 | grep -c "warning: no comment"`
  Expected: a count above 0, and the build FAILS.

- [ ] **Step 3: Add TypeDoc**

  - Run `npm --prefix frontend i -D typedoc`.
  - Settings in `frontend/typedoc.json`:
    - `entryPointStrategy: "expand"`, `entryPoints: ["src"]`;
    - `exclude: ["src/**/*.test.*", "src/test/**", "src/main.tsx", "src/vite-env.d.ts"]`;
    - `out: "../docs/api/frontend"`;
    - `validation: { notDocumented: true }`, `treatWarningsAsErrors: true`;
    - `excludePrivate: false`, `readme: "none"`, `name: "LiveTracking frontend"`.

- [ ] **Step 4: Verify TypeDoc fails today for the right reason**

  Run: `npm --prefix frontend run docs 2>&1 | grep -c "does not have any documentation"`
  Expected: a count above 0. No error may mention `src/test` or `main.tsx`.

- [ ] **Step 5: Write `scripts/build-docs.sh`**

  - Starts with `set -euo pipefail`.
  - Runs `mvn -q javadoc:aggregate`, then copies `target/reports/apidocs` to `docs/api/java`. Check the actual output path the first time it runs.
  - Runs `npm --prefix frontend run docs`.
  - Ends with `echo "API docs in docs/api"`.
  - Make it executable with `chmod +x`.

- [ ] **Step 6: Commit**

  `git add pom.xml frontend/package.json frontend/package-lock.json frontend/typedoc.json scripts/build-docs.sh && git commit -m "build: enforce Javadoc/TSDoc completeness and add API doc generation"`

### Tasks 2–4: Javadoc, one task per module group

These run in parallel and touch no shared files.
- **Task 2:** `contracts`, `gateway`, `auth-service`.
- **Task 3:** `fleet-service`.
- **Task 4:** `tracking-service`, `gps-simulator`.

**Files:** every `src/main/java/**/*.java` in the assigned modules. Comments only.

**Interfaces:**
- Consumes: Task 1's doclint check.

- [ ] **Step 1: List what is missing**

  Run `mvn -q verify -DskipTests -pl <modules> -am 2>&1 | grep "warning:"`. Record the count.

- [ ] **Step 2: Write the Javadoc file by file, following the Global Constraints**

  Read each method before describing it. Exceptions must match the code, including `ConflictException`, `NotFoundException`, `ForbiddenException`, `UpstreamException`, `InvalidCredentialsException` and `EmailTakenException`, and when each is thrown. Put inline comments only on the non-obvious spots:
  - `SimulatorState.advance` / `routePosition` / `bearing`;
  - the SQL in `TrackingRepository`;
  - the step in `DriverService.create` that deletes the new login if saving the driver fails;
  - `StatsService.compute` (window boundaries, fallback distance).

- [ ] **Step 3: Verify that doclint passes**

  Run: `mvn -q verify -DskipTests -pl <modules> -am`
  Expected: BUILD SUCCESS, 0 javadoc warnings.

- [ ] **Step 4: Verify that behaviour is unchanged**

  Run: `mvn -q test -pl <modules>`. Integration tests and the Colima variables are needed for fleet and tracking: `DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`.
  Expected: all tests pass. `git diff --stat` shows only `.java` files under `src/main`.

- [ ] **Step 5: Commit**

  `docs(<module>): Javadoc for every class, method and field`

### Tasks 5–6: TSDoc, in parallel

- **Task 5:** `src/app`, `src/api`, `src/auth`, `src/components`, `src/config.ts`, `src/contracts`, `src/pages`, `src/theme`, `src/features/{auth,drivers,vehicles}`.
- **Task 6:** `src/features/{map,live,rides,history,stats,notifications}`.

**Interfaces:**
- Consumes: Task 1's `npm run docs`.

- [ ] **Step 1: List what is missing**

  Run `npm --prefix frontend run docs 2>&1 | grep "does not have any documentation" | grep -E "<your folders>"`.

- [ ] **Step 2: Write TSDoc following the Global Constraints**

  - Components: one line on what they render, plus `@param props` describing the important props, or document the props type's fields.
  - Hooks: what they fetch, the query key, and what they return.
  - API functions: the endpoint and the errors they surface (`ApiError` status).

- [ ] **Step 3: Verify**

  Run `npm --prefix frontend run docs 2>&1 | grep -E "<your folders>"`.
  Expected: no output for your folders.

- [ ] **Step 4: Verify unchanged behaviour**

  Run `npm --prefix frontend run lint && npm --prefix frontend test && npm --prefix frontend run build`.
  Expected: lint reports 0 warnings, all tests pass, and the build succeeds.

- [ ] **Step 5: Commit**

  `docs(frontend): TSDoc for <area>`

### Task 7: E2E suite and test runner

**Files:**
- Create: `e2e/package.json` with devDependency `@playwright/test` and script `"test": "playwright test"`.
- Create: `e2e/playwright.config.ts` with `baseURL` from `E2E_BASE_URL`, default `http://localhost:3000`, `workers: 1`, `retries: 0`, `trace: "retain-on-failure"` and the chromium project.
- Create: `e2e/tsconfig.json`.
- Create: `e2e/support/accounts.ts`, which exports `accounts.dispatcher`, `accounts.driver1` and `accounts.driver3`, each `{ email: string; password: string }`, read from `../contracts/src/main/resources/seed/users.json`.
- Create: `e2e/support/login.ts`, which exports `login(page: Page, account: Account): Promise<void>`.
- Create: `e2e/tests/auth.spec.ts`, `e2e/tests/fleet-admin.spec.ts` and `e2e/tests/ride-lifecycle.spec.ts`.
- Create: `scripts/test-all.sh`.
- Modify: `.gitignore`: add `e2e/node_modules/`, `e2e/test-results/` and `e2e/playwright-report/`.

**Interfaces:**
- Consumes: the running stack (`docker compose up -d --wait`). Seed users: dispatcher, driver1 (Andrei Pop) and driver3 (Vlad Mureșan). Seed trucks: CJ-01-TRK … CJ-05-TRK.

Selectors: read the redesigned UI first and prefer `getByRole` / `getByLabel` / `getByText`. If a control has no accessible name, add an `aria-label` in the frontend. That is the only frontend change allowed, and the frontend tests must still pass.

- [ ] **Step 1: Write `auth.spec.ts`**

  The tests:
  - `dispatcher lands on the map`: expect the URL to match `/\/map$/`.
  - `driver lands on their ride`: expect the URL to match `/\/ride$/`.
  - `wrong password shows an error`: expect the text `Invalid email or password.`.
  - `driver cannot open vehicles`: after `page.goto('/vehicles')`, expect the URL to match `/\/ride$/`.

- [ ] **Step 2: Write `fleet-admin.spec.ts`**

  The suffix is `Date.now().toString(36).slice(-4).toUpperCase()`.
  - Vehicle: add `CJ-E2E-<suffix>`, with the depot set by clicking the picker map. Edit the model to `E2E Model 2`. Delete it. Assert the row appears, changes, then disappears.
  - Driver: add `e2e-<suffix>@livetracking.test`, password `e2e-pass-123`, name `E2E Driver <suffix>`. Edit the phone. Delete it. Make the same assertions.

- [ ] **Step 3: Write `ride-lifecycle.spec.ts`**

  This is one serial test with two browser contexts:
  1. **Dispatcher creates the ride.** Origin search `Piata Unirii Cluj`, picking the option containing `Unirii`. Destination search `Iulius Mall Cluj`, picking the option containing `Iulius`. Next. Expect the preview text to match `/km/`. Save.
  2. **Dispatcher assigns.** Open the new ride, click the first suggested truck and choose the driver `Vlad Mureșan`. Assign. Expect the row to show the truck plate.
  3. **driver3 starts the ride.** Log in, expect the ride's origin label, and click `Start ride`.
  4. **Dispatcher gets the start notification.** Expect the toast `Ride started` within 15 s.
  5. **The truck moves.** On the driver page, read the truck marker's position or the progress value twice, 3 s apart. Expect a change, using `expect.poll`.
  6. **Dispatcher gets the completion notification.** Expect the toast `Ride completed` within 60 s. Click the notification, then expect the ride view dialog to contain `Piața Unirii` (or the label used) and a driven-path map.
  7. **driver3's history.** Expect the history list to show the ride.
  8. **Stats.** Read the completed count on the dashboard before step 1 and after step 6. Expect it to be one higher.

- [ ] **Step 4: Run the suite against the stack**

  Run: `cd e2e && npm i && npx playwright install chromium && npx playwright test`
  Expected: 3 files, all tests PASS.

- [ ] **Step 5: Write `scripts/test-all.sh`**

  - Starts with `set -uo pipefail`.
  - Accepts the flag `--skip-e2e`.
  - Exports the Colima `DOCKER_HOST` / `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE` when `~/.colima/default/docker.sock` exists.
  - `docker info` must succeed, or the script exits 2 with `Docker is not running (start Colima)`.
  - For E2E, runs `docker compose up -d --wait` first.
  - The stages are `stage "Backend (mvn verify)" mvn -q verify`, `stage "Frontend (vitest)" npm --prefix frontend test` and `stage "E2E (playwright)" npm --prefix e2e test`. Each stage records PASS or FAIL and its duration in seconds.
  - Prints a summary table and exits 1 if any stage failed.
  - Make sure `mvn verify` actually runs the fleet ITs (failsafe is configured in `fleet-service/pom.xml`).

- [ ] **Step 6: Verify the runner**

  - `scripts/test-all.sh --skip-e2e`: expect two PASS lines and exit 0.
  - With Docker stopped, or simulated by `DOCKER_HOST=unix:///nonexistent`: expect the clear message and exit 2.

- [ ] **Step 7: Commit**

  `test(e2e): Playwright suite for auth, fleet admin and the ride lifecycle; add test-all runner`

### Task 8: Generate and commit the API docs

The remaining tasks run after Tasks 2–7 are merged into `course-documentation`.

- [ ] **Step 1:** Run `scripts/build-docs.sh`. Expected: both generators succeed with 0 warnings.
- [ ] **Step 2:** Check that `docs/api/java/index.html` and `docs/api/frontend/index.html` exist.
- [ ] **Step 3:** Commit: `docs: generated Javadoc and TypeDoc API reference`.

### Task 9: The course document (Claude Doc)

- [ ] **Step 1:** Take screenshots from `http://localhost:3000`:
  - **Dispatcher:** login, map with a moving truck, rides list, create ride with preview, assign dialog, completed ride view, vehicles, drivers, dashboard, notification bell.
  - **Driver:** current ride with the live map, history, dashboard.
- [ ] **Step 2:** Create the doc with the spec's 8 sections and the cover. Use English and 12 pt. The main body is about 10 pages and contains no source code. The architecture diagram and the sequence diagram are embedded as images or diagram blocks.
- [ ] **Step 3:** Check the doc against the course list:
  - names and group on the cover;
  - prototypes are referenced through the API docs;
  - contexts and usage examples are present;
  - inputs and outputs are covered;
  - no test-results section and no alternatives section.

### Task 10: Final verification and PR

- [ ] **Step 1:** Run `scripts/test-all.sh`. Expected: three PASS lines, exit 0.
- [ ] **Step 2:** Run `mvn -q verify -DskipTests` and `npm --prefix frontend run docs`. Expected: 0 doc warnings.
- [ ] **Step 3:** Push `course-documentation` and open the PR, with a link to the Claude Doc in the body.
