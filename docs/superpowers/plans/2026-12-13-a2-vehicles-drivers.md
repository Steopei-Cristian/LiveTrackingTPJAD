# Track A, Plan 2: Vehicles and Drivers Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A dispatcher can create, list, edit and delete vehicles and drivers in the frontend; creating a driver also creates their login; the simulator can load the truck list.

**Architecture:** `fleet-service` gains security, the `vehicles` and `drivers` tables and their REST endpoints. Driver creation calls `auth-service` over HTTP first and compensates if its own save fails. Vehicle changes are announced on RabbitMQ after commit.

**Tech Stack:** Spring Web, Spring Data JPA, Spring Security resource server, Spring AMQP, `RestClient`, React, TanStack Query, MUI, `react-map-gl`.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md` sections 5.2, 6, 7.1, 7.2, 8.2, 9.1.

**Depends on:** plan A1 merged (tokens, `POST /internal/users`).

## Global Constraints

All of `2026-12-13-00-foundation.md`, "Global Constraints" and "Conventions". In addition:

- Every `/api/vehicles/**` and `/api/drivers/**` endpoint requires role `DISPATCHER`.
- Create returns 201 with the created body; update returns 200; delete returns 204.
- `free` in `VehicleResponse` and `DriverResponse` comes from the `Availability` interface of Task 1. In this plan it is always `true`; plan A3 supplies the real answer.
- Plates are stored trimmed and upper-cased.

## Review Focus

- A plate that differs only by case or spaces (`cj-01-trk `) from an existing one: 409, not a duplicate. Test in Task 2.
- auth-service down while creating a driver: 502 with a readable message and no driver row. Test in Task 4.
- The driver row fails to save after the login was created: the login is deleted again. Test in Task 4.
- Depot coordinates out of range (latitude 123): 400. Test in Task 2.
- Deleting a vehicle that does not exist: 404, and no `vehicle.deleted` event. Test in Task 2.

---

### Task 1: Fleet security, errors and availability

**Files:**
- Modify: `fleet-service/pom.xml` (add `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server`; test scope `spring-security-test`)
- Create: `fleet-service/src/main/java/com/livetracking/fleet/config/SecurityConfig.java`, `GlobalExceptionHandler.java`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/common/NotFoundException.java`, `ConflictException.java`, `UpstreamException.java`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/availability/Availability.java`, `NoRidesAvailability.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/config/SecurityConfigTest.java`

**Interfaces:**
- Produces:
  - `SecurityConfig`: stateless; `JwtDecoder` from `jwt.public-key-location` (`@ConditionalOnMissingBean`); a `JwtAuthenticationConverter` that turns claim `role` into authority `ROLE_<role>`; `permitAll` for `/internal/**` and `/actuator/health`; `/api/vehicles/**`, `/api/drivers/**` and `/api/fleet/**` need `DISPATCHER`; any other `/api/**` needs authentication (plan A3 narrows the ride routes). 401 and 403 bodies are `ErrorResponse`.
  - Exceptions, each `RuntimeException` with a message constructor. `GlobalExceptionHandler` maps `NotFoundException` to 404, `ConflictException` to 409, `UpstreamException` to 502, `MethodArgumentNotValidException` and `HttpMessageNotReadableException` to 400.
  - `interface Availability { Set<UUID> busyVehicleIds(); Set<UUID> busyDriverIds(); }`. `NoRidesAvailability` returns empty sets and is annotated `@Component @ConditionalOnMissingBean(Availability.class)`.

- [ ] **Step 1: Write the failing test** (`@WebMvcTest` over a test-only controller with `GET /api/vehicles/ping` and `GET /internal/ping`, using `SecurityMockMvcRequestPostProcessors.jwt()`):

```java
@Test void rejectsARequestWithoutAToken()        // GET /api/vehicles/ping -> 401, $.status = 401
@Test void rejectsADriverOnDispatcherEndpoints() // jwt().authorities(ROLE_DRIVER) -> 403, $.status = 403
@Test void acceptsADispatcher()                  // ROLE_DISPATCHER -> 200
@Test void leavesInternalEndpointsOpen()         // GET /internal/ping without token -> 200
```

Add a unit test of the converter: a `Jwt` with `role = "DISPATCHER"` yields authority `ROLE_DISPATCHER` and name equal to `sub`.

- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest=SecurityConfigTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): security and error handling`.

### Task 2: Vehicles API

**Files:**
- Create: `fleet-service/src/main/resources/db/migration/V1__vehicles_and_drivers.sql`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/vehicle/Vehicle.java`, `VehicleRepository.java`, `VehicleService.java`, `VehicleController.java`, `VehicleEvents.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/vehicle/VehicleServiceTest.java`, `VehicleControllerTest.java`

**Interfaces:**
- Consumes: `Availability`, `RabbitTemplate`, `Events.EXCHANGE`, `VehicleCreatedEvent`, `VehicleDeletedEvent`.
- Produces:
  - Migration: `vehicles(id uuid pk, plate varchar(20) unique not null, model varchar(100) not null, depot_lat double precision not null, depot_lon double precision not null)` and `drivers(id uuid pk, user_id uuid unique not null, name varchar(200) not null, phone varchar(50) not null, licence_no varchar(50) not null)`.
  - `VehicleService`: `List<VehicleResponse> list()`, `VehicleResponse get(UUID)`, `VehicleResponse create(VehicleRequest)`, `VehicleResponse update(UUID, VehicleRequest)`, `void delete(UUID)`, and for other features `Vehicle require(UUID id)` (throws `NotFoundException("Vehicle not found.")`).
  - `VehicleEvents`: a `@TransactionalEventListener(phase = AFTER_COMMIT)` that sends `VehicleCreatedEvent` with routing key `Events.VEHICLE_CREATED` and `VehicleDeletedEvent` with `Events.VEHICLE_DELETED`. The service raises them with `ApplicationEventPublisher`.
  - `GET/POST /api/vehicles`, `GET/PUT/DELETE /api/vehicles/{id}`.
  - Messages: `A vehicle with plate CJ-01-TRK already exists.` (409), `Vehicle not found.` (404).

- [ ] **Step 1: Write the failing tests.** `VehicleServiceTest` (`@SpringBootTest`, Testcontainers Postgres, `@MockitoBean RabbitTemplate`):

```java
@Test void createsAVehicleAndAnnouncesIt()      // saved; verify convertAndSend(EXCHANGE, "vehicle.created",
                                                //   new VehicleCreatedEvent(id, 46.77, 23.62)); response.free() is true
@Test void normalisesThePlate()                 // " cj-09-trk " stored as "CJ-09-TRK"
@Test void rejectsADuplicatePlateIgnoringCase() // ConflictException "A vehicle with plate CJ-09-TRK already exists."
@Test void updatesAVehicle()                    // model and depot change; no event
@Test void deletesAVehicleAndAnnouncesIt()      // gone; verify "vehicle.deleted" with VehicleDeletedEvent(id)
@Test void deletingAnUnknownVehicleFailsWithoutAnEvent() // NotFoundException; verifyNoInteractions(rabbitTemplate)
```

`VehicleControllerTest` (`@WebMvcTest(VehicleController.class)`, mocked service, `jwt()` dispatcher):

```java
@Test void createReturns201WithTheBody()
@Test void rejectsALatitudeOutOfRange()         // depotLat 123 -> 400
@Test void rejectsABlankPlate()                 // 400
@Test void unknownVehicleIs404WithMessage()     // service throws NotFoundException -> $.message "Vehicle not found."
@Test void deleteReturns204()
```

- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest='Vehicle*Test'`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): vehicles API`.

### Task 3: Internal vehicles endpoint

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/vehicle/InternalVehicleController.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/vehicle/InternalVehicleControllerTest.java`

**Interfaces:**
- Produces: `GET /internal/vehicles` returning `List<InternalVehicleResponse>` for every vehicle, without a token.

- [ ] **Step 1: Write the failing test:** with two vehicles saved, `GET /internal/vehicles` without a token returns 200 and a JSON array of 2 objects with exactly the fields `vehicleId`, `depotLat`, `depotLon`.
- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest=InternalVehicleControllerTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): internal vehicles endpoint`.

### Task 4: Drivers API

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/auth/AuthClient.java`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/driver/Driver.java`, `DriverRepository.java`, `DriverService.java`, `DriverController.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/auth/AuthClientTest.java`, `fleet-service/src/test/java/com/livetracking/fleet/driver/DriverServiceTest.java`, `DriverControllerTest.java`

**Interfaces:**
- Consumes: `services.auth-url`, `InternalPaths.USERS`, `CreateUserRequest`, `CreateUserResponse`.
- Produces:
  - `AuthClient` (built on `RestClient`): `UUID createDriverLogin(String email, String password)` and `void deleteLogin(UUID userId)`. A 409 from auth becomes `ConflictException` with auth's message; a connection failure or 5xx becomes `UpstreamException("The auth service could not be reached.")`.
  - `DriverRepository` with `Optional<Driver> findByUserId(UUID userId)`.
  - `DriverService`: `list()`, `get(UUID)`, `create(DriverCreateRequest)`, `update(UUID, DriverUpdateRequest)`, `delete(UUID)`, `Driver require(UUID id)` (throws `NotFoundException("Driver not found.")`).
    - `create`: call `createDriverLogin`; save the driver with the returned user id; if the save throws, call `deleteLogin` and rethrow.
    - `delete`: delete the driver row, then call `deleteLogin`.
  - `GET/POST /api/drivers`, `GET/PUT/DELETE /api/drivers/{id}`.

- [ ] **Step 1: Write the failing tests.** `AuthClientTest` (`@RestClientTest(AuthClient.class)` with `MockRestServiceServer`):

```java
@Test void createsALoginAndReturnsItsId()   // expects POST {auth-url}/internal/users with role "DRIVER"; 201 {userId}
@Test void turnsA409IntoAConflictWithAuthsMessage()
@Test void turnsA500IntoAnUpstreamError()   // message "The auth service could not be reached."
@Test void deletesALogin()                  // expects DELETE {auth-url}/internal/users/{id}
```

`DriverServiceTest` (Mockito: `AuthClient`, `DriverRepository`, `Availability`):

```java
@Test void createsTheLoginFirstThenTheDriver()  // InOrder: authClient.createDriverLogin, repository.save; response.userId()
@Test void savesNothingWhenAuthIsDown()         // createDriverLogin throws UpstreamException; verify(repository, never()).save
@Test void removesTheLoginWhenTheSaveFails()    // save throws; verify(authClient).deleteLogin(userId); exception rethrown
@Test void deletingADriverRemovesItsLogin()
@Test void unknownDriverIsNotFound()            // NotFoundException "Driver not found."
```

`DriverControllerTest`: create returns 201; a 7-character password returns 400; an invalid email returns 400; a driver token returns 403.

- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest='AuthClientTest,Driver*Test'`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(fleet): drivers API`.

### Task 5: Seed vehicles and drivers

**Files:**
- Create: `fleet-service/src/main/java/com/livetracking/fleet/seed/DevFleetSeeder.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/seed/DevFleetSeederTest.java`

**Interfaces:**
- Produces: an `ApplicationRunner` that inserts classpath `/seed/vehicles.json` when `vehicles` is empty and `/seed/drivers.json` when `drivers` is empty, with their fixed ids, directly through the repositories: no events, no auth calls (auth seeds the matching logins itself). Enabled by `seed.enabled` (default `true`).

- [ ] **Step 1: Write the failing test:** after startup there are 5 vehicles and 3 drivers; vehicle `…0101` has plate `CJ-01-TRK`; driver `…0021` has user id `…0011`; running the seeder again changes nothing.
- [ ] **Step 2:** Run `mvn -pl fleet-service -am test -Dtest=DevFleetSeederTest`. Expected: FAIL.
- [ ] **Step 3:** Implement. Give tests that count rows `seed.enabled=false`.
- [ ] **Step 4:** Run `mvn -pl fleet-service -am verify`. Expected: all fleet tests PASS.
- [ ] **Step 5:** Commit: `feat(fleet): seed vehicles and drivers`.

### Task 6: Vehicles page

**Files:**
- Create: `frontend/src/features/vehicles/vehiclesApi.ts`, `VehiclesTable.tsx`, `VehicleFormDialog.tsx`
- Create: `frontend/src/components/PointPickerMap.tsx`, `frontend/src/components/ConfirmDialog.tsx`
- Create: `frontend/src/test/mockMap.tsx`
- Modify: `frontend/src/pages/VehiclesPage.tsx`
- Test: `frontend/src/features/vehicles/VehiclesPage.test.tsx`

**Interfaces:**
- Produces:
  - `vehiclesApi.ts`: hooks `useVehicles()`, `useCreateVehicle()`, `useUpdateVehicle()`, `useDeleteVehicle()` on query key `['vehicles']`; mutations invalidate it.
  - `PointPickerMap({ value: LatLon | null, onChange: (point: LatLon) => void, height?: number })`: a Mapbox map from `react-map-gl/mapbox` centred on `value` or on Cluj-Napoca (46.7712, 23.6236, zoom 11); a click calls `onChange`; `value` is shown as a marker. Plan A3 reuses it.
  - `ConfirmDialog({ open, title, message, confirmLabel, onConfirm, onCancel })`.
  - `mockMap.tsx`: a `vi.mock('react-map-gl/mapbox', ...)` factory whose `Map` renders a `div` with `data-testid="map"` and calls `onClick({ lngLat: { lat: 46.78, lng: 23.64 } })` when clicked, and whose `Marker` renders its children. Every map test in both tracks uses it.
  - Page: heading `Vehicles`; a table with columns Plate, Model, Depot, Status (`Free` or `On a ride`); an `Add vehicle` button; per row `Edit` and `Delete`. Delete asks for confirmation. An `ApiError` from a mutation is shown in an alert inside the dialog. Empty table text: `No vehicles yet.`

- [ ] **Step 1: Write the failing test** (render the page in `QueryClientProvider`, stub `fetch` per URL and method):

```tsx
it('lists vehicles with their status')                 // row 'CJ-01-TRK', 'Volvo FH16', 'Free'
it('shows the empty state')                            // 'No vehicles yet.'
it('creates a vehicle with a depot picked on the map') // fill Plate and Model, click the map, Save ->
                                                       // POST body {plate, model, depotLat: 46.78, depotLon: 23.64}
it('keeps Save disabled until a depot is picked')
it('shows the server message when the plate is taken') // POST -> 409 -> alert text
it('deletes a vehicle after confirmation')             // DELETE /api/vehicles/{id} called once
```

- [ ] **Step 2:** Run `npm test` in `frontend/`. Expected: new tests FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `npm test && npm run build`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(frontend): vehicles page`.

### Task 7: Drivers page

**Files:**
- Create: `frontend/src/features/drivers/driversApi.ts`, `DriversTable.tsx`, `DriverFormDialog.tsx`
- Modify: `frontend/src/pages/DriversPage.tsx`
- Test: `frontend/src/features/drivers/DriversPage.test.tsx`

**Interfaces:**
- Produces: hooks `useDrivers()`, `useCreateDriver()`, `useUpdateDriver()`, `useDeleteDriver()` on query key `['drivers']`. Page: heading `Drivers`; columns Name, Phone, Licence, Status; `Add driver` opens a form with Email, Password (minimum 8 characters), Name, Phone, Licence number; `Edit` opens the same form without Email and Password. Empty text: `No drivers yet.`

- [ ] **Step 1: Write the failing test:**

```tsx
it('lists drivers')
it('creates a driver with a login')                // POST body has email, password, name, phone, licenceNo
it('rejects a password shorter than 8 characters') // fetch not called; field error shown
it('edits a driver without asking for a password') // PUT body has only name, phone, licenceNo
it('shows the server message when the email is taken')
```

- [ ] **Step 2:** Run `npm test`. Expected: new tests FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `npm test && npm run build`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(frontend): drivers page`.

### Task 8: Check on the running stack

- [ ] **Step 1:** Run `docker compose down -v && docker compose up --build -d --wait`.
- [ ] **Step 2:** In the app as dispatcher: the Vehicles page lists 5 trucks and the Drivers page 3 drivers.
- [ ] **Step 3:** Add a driver, log out, log in as that driver. Expected: lands on Current ride.
- [ ] **Step 4:** Add a vehicle. In the RabbitMQ console (`http://localhost:15672`), exchange `trucks.events` shows a publish. If plan B1 is merged, set `SIMULATOR_VEHICLE_SOURCE=fleet` in `.env`, restart, and confirm with the track B owner that the new truck reports positions and a deleted one stops.
