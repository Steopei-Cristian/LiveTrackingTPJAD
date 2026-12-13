# Track A, Plan 1: Auth Service, Gateway Security, Login Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A dispatcher or driver can log in through the frontend and receives an RS256 JWT that the gateway accepts.

**Architecture:** `auth-service` stores users, checks passwords with BCrypt and signs tokens with the RSA private key from `secrets/`. The gateway verifies every `/api/**` request except login with the public key. The login page stores the token and routes by role.

**Tech Stack:** Spring Security, `spring-boot-starter-oauth2-resource-server` (Nimbus JOSE), Flyway, React, TanStack Query, MUI.

**Spec:** `docs/superpowers/specs/2026-12-13-truck-tracking-design.md` sections 4.3, 5.1, 7.1, 7.2, 7.4, 9.

## Global Constraints

All of `2026-12-13-00-foundation.md`, "Global Constraints" and "Conventions". In addition:

- Token lifetime is `jwt.ttl` (8h). Claims: `sub` = user id, `role`, `iat`, `exp`. Header `alg` = `RS256`.
- Login failure message is always `Invalid email or password.`, whether the email is unknown or the password is wrong.
- Passwords are stored only as BCrypt hashes. No endpoint returns a password or hash.
- No self-registration, refresh token or password reset.

## Review Focus

- Email with different case or surrounding spaces (`Dispatcher@LiveTracking.test `): login must succeed; emails are compared trimmed and case-insensitively. Test in Task 3.
- A second `POST /internal/users` with an email that differs only by case: 409, not a second account. Test in Task 4.
- A token signed with a different key, or expired: the gateway answers 401 with an `ErrorResponse` body, never forwards it. Test in Task 6.
- A browser preflight (`OPTIONS`) without a token: the gateway must answer it, or every call from the frontend fails. Test in Task 6.
- A logged-in user opening `/login`: sent to their home route, not shown the form. Test in Task 7.

---

### Task 1: Users table

**Files:**
- Create: `auth-service/src/main/resources/db/migration/V1__users.sql`
- Create: `auth-service/src/main/java/com/livetracking/auth/user/UserAccount.java`, `UserRepository.java`
- Test: `auth-service/src/test/java/com/livetracking/auth/user/UserRepositoryTest.java`

**Interfaces:**
- Produces: `UserAccount` (JPA entity, table `users`: `id uuid` primary key, `email varchar(320)` unique and stored lower-case, `password_hash varchar(100)`, `role varchar(20)`, `created_at timestamptz`); constructor `UserAccount(UUID id, String email, String passwordHash, Role role)` lower-cases and trims the email. `UserRepository extends JpaRepository<UserAccount, UUID>` with `Optional<UserAccount> findByEmail(String email)` and `boolean existsByEmail(String email)`.

- [ ] **Step 1: Write the failing test** (`@DataJpaTest` with the Testcontainers Postgres from `AuthServiceApplicationTests`, `@AutoConfigureTestDatabase(replace = NONE)`):

```java
@Test void storesEmailLowerCasedAndFindsIt() {
    repository.save(new UserAccount(UUID.randomUUID(), " Dana@Example.COM ", "hash", Role.DRIVER));
    assertThat(repository.findByEmail("dana@example.com")).isPresent();
}
@Test void rejectsASecondUserWithTheSameEmail() {
    repository.saveAndFlush(new UserAccount(UUID.randomUUID(), "a@b.test", "h", Role.DRIVER));
    assertThatThrownBy(() -> repository.saveAndFlush(new UserAccount(UUID.randomUUID(), "a@b.test", "h", Role.DRIVER)))
        .isInstanceOf(DataIntegrityViolationException.class);
}
```

- [ ] **Step 2:** Run `mvn -pl auth-service -am test -Dtest=UserRepositoryTest`. Expected: FAIL, `UserAccount` does not exist.
- [ ] **Step 3:** Write the migration, entity and repository.
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(auth): users table`.

### Task 2: Token issuing

**Files:**
- Modify: `auth-service/pom.xml` (add `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server`)
- Create: `auth-service/src/main/java/com/livetracking/auth/token/JwtProperties.java`, `JwtConfig.java`, `TokenService.java`
- Test: `auth-service/src/test/java/com/livetracking/auth/token/TokenServiceTest.java`

**Interfaces:**
- Produces: `@ConfigurationProperties("jwt") record JwtProperties(Resource privateKeyLocation, Resource publicKeyLocation, Duration ttl)`. `JwtConfig` exposes a `JwtEncoder` (`NimbusJwtEncoder` over the RSA key pair read with `RsaKeyConverters.pkcs8()` and `RsaKeyConverters.x509()`) and a `Clock`. `TokenService(JwtEncoder encoder, JwtProperties properties, Clock clock)` with `String issue(UUID userId, Role role)`.

- [ ] **Step 1: Write the failing test.** Generate an RSA key pair in the test, build the encoder and a `NimbusJwtDecoder.withPublicKey(...)`, fix the clock at `2026-12-13T10:00:00Z`, ttl 8h:

```java
@Test void issuesAnRs256TokenWithSubjectRoleAndExpiry() {
    Jwt jwt = decoder.decode(service.issue(USER_ID, Role.DISPATCHER));
    assertThat(jwt.getHeaders().get("alg")).isEqualTo("RS256");
    assertThat(jwt.getSubject()).isEqualTo(USER_ID.toString());
    assertThat(jwt.getClaimAsString(JwtClaims.ROLE)).isEqualTo("DISPATCHER");
    assertThat(jwt.getExpiresAt()).isEqualTo(Instant.parse("2026-12-13T18:00:00Z"));
}
```

The decoder needs a clock too: give its `JwtTimestampValidator` the same fixed clock.

- [ ] **Step 2:** Run `mvn -pl auth-service -am test -Dtest=TokenServiceTest`. Expected: FAIL to compile.
- [ ] **Step 3:** Implement the three classes.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(auth): issue RS256 tokens`.

### Task 3: Login endpoint

**Files:**
- Create: `auth-service/src/main/java/com/livetracking/auth/login/AuthController.java`, `AuthService.java`, `InvalidCredentialsException.java`
- Create: `auth-service/src/main/java/com/livetracking/auth/config/SecurityConfig.java`, `GlobalExceptionHandler.java`
- Test: `auth-service/src/test/java/com/livetracking/auth/login/AuthControllerTest.java`

**Interfaces:**
- Consumes: `UserRepository`, `TokenService.issue`.
- Produces: `POST /api/auth/login` taking `LoginRequest`, returning 200 `LoginResponse`. `SecurityConfig`: stateless, CSRF off, a `PasswordEncoder` bean (`BCryptPasswordEncoder`), and `permitAll` for `/api/auth/login`, `/internal/**`, `/actuator/health`; everything else denied. `GlobalExceptionHandler` (`@RestControllerAdvice`) maps `InvalidCredentialsException` to 401, `MethodArgumentNotValidException` to 400 with the first field message, and returns `ErrorResponse`.

- [ ] **Step 1: Write the failing test** (`@WebMvcTest(AuthController.class)` importing `SecurityConfig` and `GlobalExceptionHandler`, `AuthService` real with mocked `UserRepository` and `TokenService`, real `BCryptPasswordEncoder`):

```java
@Test void returnsTokenUserIdAndRole()            // 200, $.token = "signed", $.role = "DISPATCHER", $.userId = id
@Test void acceptsEmailInAnyCaseWithSpaces()      // body email " Dispatcher@LiveTracking.test " -> 200
@Test void rejectsAWrongPassword()                // 401, $.message = "Invalid email or password."
@Test void rejectsAnUnknownEmailWithTheSameMessage() // 401, same message
@Test void rejectsABlankPassword()                // 400, $.status = 400
```

- [ ] **Step 2:** Run `mvn -pl auth-service -am test -Dtest=AuthControllerTest`. Expected: FAIL.
- [ ] **Step 3:** Implement. `AuthService.login(LoginRequest)` trims and lower-cases the email before the lookup.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(auth): login endpoint`.

### Task 4: Internal users API

**Files:**
- Create: `auth-service/src/main/java/com/livetracking/auth/user/InternalUserController.java`, `UserService.java`, `EmailTakenException.java`
- Modify: `GlobalExceptionHandler.java` (map `EmailTakenException` to 409)
- Test: `auth-service/src/test/java/com/livetracking/auth/user/InternalUserControllerTest.java`

**Interfaces:**
- Produces: `POST /internal/users` taking `CreateUserRequest`, returning 201 `CreateUserResponse(userId)`; `DELETE /internal/users/{id}` returning 204 whether or not the user existed. `UserService.create(String email, String rawPassword, Role role): UUID` and `delete(UUID id)`.

- [ ] **Step 1: Write the failing test** (`@SpringBootTest` + `@AutoConfigureMockMvc` with Testcontainers Postgres):

```java
@Test void createsALoginThatCanLogIn()        // POST /internal/users 201, then POST /api/auth/login 200
@Test void rejectsATakenEmailIgnoringCase()   // second POST with "A@B.test" -> 409, message "A user with this email already exists."
@Test void deletesALogin()                    // DELETE 204, then login 401
@Test void deletingAnUnknownIdIsNotAnError()  // DELETE random id -> 204
```

- [ ] **Step 2:** Run `mvn -pl auth-service -am test -Dtest=InternalUserControllerTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(auth): internal users API`.

### Task 5: Seed users

**Files:**
- Create: `auth-service/src/main/java/com/livetracking/auth/user/DevUserSeeder.java`
- Test: `auth-service/src/test/java/com/livetracking/auth/user/DevUserSeederTest.java`

**Interfaces:**
- Produces: an `ApplicationRunner` that, when the `users` table is empty, inserts every entry of classpath `/seed/users.json` with its fixed `id`, hashing the password. Enabled by `seed.enabled` (default `true` in `application.yml`).

- [ ] **Step 1: Write the failing test** (`@SpringBootTest`, Testcontainers Postgres):

```java
@Test void seedsFourUsersWithTheirFixedIds() {
    assertThat(repository.count()).isEqualTo(4);
    assertThat(repository.findById(UUID.fromString("00000000-0000-0000-0000-000000000001")))
        .get().extracting(UserAccount::getRole).isEqualTo(Role.DISPATCHER);
}
@Test void doesNothingWhenUsersExist()  // run the seeder again -> count stays 4
```

- [ ] **Step 2:** Run `mvn -pl auth-service -am test -Dtest=DevUserSeederTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `mvn -pl auth-service -am verify`. Expected: all auth tests PASS.
- [ ] **Step 5:** Commit: `feat(auth): seed development users`.

### Task 6: Gateway token check

**Files:**
- Modify: `gateway/pom.xml` (add `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server`)
- Create: `gateway/src/main/java/com/livetracking/gateway/SecurityConfig.java`
- Test: `gateway/src/test/java/com/livetracking/gateway/SecurityConfigTest.java`

**Interfaces:**
- Produces: a `SecurityWebFilterChain`: CSRF off; `permitAll` for `OPTIONS` requests, `/api/auth/login`, `/actuator/health` and `/ws/**` (the WebSocket token is checked by tracking-service in the STOMP CONNECT frame); every other exchange needs a valid JWT. A `ReactiveJwtDecoder` bean built from `jwt.public-key-location`, declared `@ConditionalOnMissingBean` so tests can supply their own. 401 responses carry `ErrorResponse(401, "Log in to continue.")` as JSON.

- [ ] **Step 1: Write the failing test** (`@SpringBootTest(webEnvironment = RANDOM_PORT)` with `WebTestClient`; a `@TestConfiguration` generates an RSA key pair and provides the `ReactiveJwtDecoder` for its public key; helper `token(Instant expiresAt)` signs with the private key):

```java
@Test void rejectsARequestWithoutAToken()        // GET /api/vehicles -> 401, $.message = "Log in to continue."
@Test void rejectsATokenSignedWithAnotherKey()   // -> 401
@Test void rejectsAnExpiredToken()               // -> 401
@Test void forwardsARequestWithAValidToken()     // status is not 401 and not 403 (downstream is absent in this test)
@Test void letsLoginThroughWithoutAToken()       // POST /api/auth/login -> not 401
@Test void answersAPreflightWithoutAToken()      // OPTIONS /api/vehicles with Origin http://localhost:3000 and
                                                 // Access-Control-Request-Method: GET -> 200
```

- [ ] **Step 2:** Run `mvn -pl gateway -am test -Dtest=SecurityConfigTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `SecurityConfig`.
- [ ] **Step 4:** Run `mvn -pl gateway -am verify`. Expected: PASS, including `GatewayApplicationTests` (give it `jwt.public-key-location` through the same test configuration if the key file is absent).
- [ ] **Step 5:** Commit: `feat(gateway): verify JWT on API routes`.

### Task 7: Login page

**Files:**
- Create: `frontend/src/features/auth/authApi.ts`, `frontend/src/features/auth/LoginForm.tsx`
- Modify: `frontend/src/pages/LoginPage.tsx`
- Test: `frontend/src/features/auth/LoginForm.test.tsx`

**Interfaces:**
- Consumes: `api`, `ApiError`, `saveToken`, `getSession`, `homeFor`, `paths`.
- Produces: `login(request: LoginRequest): Promise<LoginResponse>` (posts to `/api/auth/login`, saves the token). `LoginPage` shows the heading `Log in`, fields labelled `Email` and `Password`, a `Log in` button; on success navigates to `homeFor(role)`; on `ApiError` shows its message in an alert; while the request runs the button is disabled.

- [ ] **Step 1: Write the failing test** (render inside `MemoryRouter` with `AppRouter`, stub `fetch` as in `http.test.ts`):

```tsx
it('logs a dispatcher in and opens the map')        // fetch -> 200 {token: fakeToken('DISPATCHER'), ...}; heading 'Live map' appears
it('logs a driver in and opens the current ride')   // heading 'Current ride'
it('shows the server message when login fails')     // fetch -> 401 {message:'Invalid email or password.'}; alert has that text
it('sends a signed-in user away from the login page') // saveToken(fakeToken('DRIVER')); open '/login'; heading 'Current ride'
it('does not submit with an empty email')           // click Log in; fetch not called
```

- [ ] **Step 2:** Run `npm test` in `frontend/`. Expected: the new tests FAIL.
- [ ] **Step 3:** Implement. Keep the existing `AppRouter.test.tsx` passing: the login page heading stays `Log in`.
- [ ] **Step 4:** Run `npm test && npm run build`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat(frontend): login page`.

### Task 8: Check on the running stack

- [ ] **Step 1:** Run `docker compose up --build -d --wait`.
- [ ] **Step 2:** Log in with the seed dispatcher (email and password from `contracts/src/main/resources/seed/users.json`):

```bash
curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"dispatcher@livetracking.test","password":"<from users.json>"}'
```

Expected: JSON with `token`, `userId` ending `001`, `role` `DISPATCHER`.

- [ ] **Step 3:** Run `curl -s -o /dev/null -w '%{http_code}' localhost:8080/api/vehicles`. Expected: `401`. Repeat with `-H "Authorization: Bearer <token>"`. Expected: `404` (the route passes; the endpoint arrives in plan A2).
- [ ] **Step 4:** Open `http://localhost:3000`, log in as the dispatcher and as `driver1`. Expected: the dispatcher lands on Live map with four navigation links; the driver lands on Current ride with two.
- [ ] **Step 5:** Tell the track B owner that login works: plan B2 needs real tokens for its WebSocket check.
