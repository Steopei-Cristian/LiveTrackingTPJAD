# Ride Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The dispatcher is notified when a ride starts and when it completes, live and stored, through a notification bell with phone-style cards and a toast.

**Architecture:** fleet-service stores a notification in the same transaction as the ride start or completion and, after commit, publishes `notification.created`. tracking-service relays it to the dispatcher-only STOMP topic `/topic/notifications`. The frontend bell loads the stored list, opens its own STOMP connection for the topic, and navigates to the ride on click.

**Tech Stack:** Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, Spring AMQP, Spring WebSocket/STOMP, JUnit 5, Mockito, Testcontainers; React 19, TypeScript, MUI 9, TanStack Query, `@stomp/stompjs`, `dayjs`, Vitest.

**Spec:** `docs/superpowers/specs/2026-12-16-stats-and-notifications-design.md` (sections 2, 4, 5.3, 5.4, 6).

## Global Constraints

- Already done on the branch (do not redo): `NotificationType {RIDE_STARTED, RIDE_COMPLETED}`, `NotificationResponse(UUID id, NotificationType type, UUID rideId, UUID vehicleId, String title, String body, Instant createdAt, boolean read)`, `NotificationListResponse(long unreadCount, List<NotificationResponse> notifications)`, `NotificationCreatedEvent(NotificationResponse notification)`, `Events.NOTIFICATION_CREATED = "notification.created"`, `Queues.TRACKING_NOTIFICATION_CREATED = "tracking.notification.created"`, `Topics.NOTIFICATIONS = "/topic/notifications"`; TS types and `topics.notifications` in `frontend/src/contracts/`; gateway route `/api/notifications/**`; fleet `SecurityConfig` makes `/api/notifications/**` DISPATCHER; placeholder `frontend/src/features/notifications/NotificationBell.tsx` already rendered in `AppLayout` for dispatchers.
- Do not edit files owned by the statistics plan: anything under `stats`, `TrackingClient`, `TrackingRepository`, `RideRepository`, `DashboardPage`, `DriverDashboardPage`, contracts, `AppLayout.tsx`, `AppRouter.tsx`.
- Copy: titles `"Ride started"` and `"Ride completed"`; body parts joined with `" · "`: driver name, truck plate, `origin label + " → " + destination label` (missing driver/truck parts left out). Empty list: `"No notifications yet."`. Action: `"Mark all read"`.
- List limit 50, newest first. Toast shown ~5 s (`autoHideDuration={5000}`), top right.
- Testcontainers with Colima: `export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`. `*IT` classes run with `-Dit.test=`.

## Review Focus

- A repeated `ride.completed` for the same ride must not create a second notification — Task 2 IT.
- A start rejected by a business rule (e.g. truck busy) must leave no notification and publish nothing — Task 2.
- A driver must not be able to subscribe to `/topic/notifications` — Task 3.
- A live notification that is already in the list (e.g. received just after the list loaded) must not appear twice — Task 5 (dedupe by id).
- Clicking a RIDE_STARTED notification whose ride has since completed still opens the map on that truck without an error — Task 6.

---

### Task 1: Notification storage and endpoints (fleet-service)

**Files:**
- Create: `fleet-service/src/main/resources/db/migration/V3__notifications.sql`
- Create: `fleet-service/src/main/java/com/livetracking/fleet/notification/Notification.java` (JPA entity), `NotificationRepository.java`, `NotificationService.java`, `NotificationController.java`, `NotificationEvents.java`, `NotificationStored.java` (Spring application event record carrying a `NotificationResponse`)
- Test: `fleet-service/src/test/java/com/livetracking/fleet/notification/NotificationServiceTest.java`, `NotificationControllerTest.java`

**Interfaces:**
- Produces:
  - `NotificationResponse rideStarted(Ride ride)` and `NotificationResponse rideCompleted(Ride ride)` on `NotificationService` — build the body from `DriverRepository`/`VehicleRepository` lookups by the ride's ids, save the row (`created_at` from the `Clock` bean), publish `new NotificationStored(response)` with `ApplicationEventPublisher`. Must run inside the caller's transaction (`@Transactional(propagation = MANDATORY)` is acceptable).
  - `NotificationListResponse list()`, `NotificationResponse markRead(UUID id)` (404 `"Notification not found."`; already-read keeps its `read_at`), `void markAllRead()`.
  - `NotificationEvents`: `@TransactionalEventListener(phase = AFTER_COMMIT)` sends `new NotificationCreatedEvent(response)` to `Events.EXCHANGE` with routing key `Events.NOTIFICATION_CREATED` (same pattern as `RideEvents`).
  - REST: `GET /api/notifications`, `POST /api/notifications/{id}/read`, `POST /api/notifications/read-all` (204).
  - Repository: `List<Notification> findTop50ByOrderByCreatedAtDesc()`, `long countByReadAtIsNull()`, a `@Modifying` update setting `read_at` where null.

Migration columns exactly as spec 4.1, plus `CREATE INDEX notifications_created_at_idx ON notifications (created_at DESC);`.

- [ ] **Step 1: Failing tests**:
  - `NotificationServiceTest` (Mockito): `rideStartedBuildsTitleAndBodyAndPublishes` — ride with driver "Andrei Pop", truck "CJ-02-TRK", origin "Str. Fabricii", destination "Piața Mărăști" → title `"Ride started"`, body `"Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști"`, `read false`, `NotificationStored` published; `bodyLeavesOutAMissingTruck` → `"Andrei Pop · Str. Fabricii → Piața Mărăști"`; `listReturnsNewestFirstWithUnreadCount`; `markReadUnknownIs404`; `markReadKeepsAnEarlierReadAt`.
  - `NotificationControllerTest` (`@WebMvcTest` + `SecurityConfig` + `GlobalExceptionHandler`): dispatcher list → `$.unreadCount`, `$.notifications[0].title`; driver → 403; no token → 401; `POST /api/notifications/{id}/read` → 200 body; `POST /api/notifications/read-all` → 204.
- [ ] **Step 2: Run, expect FAIL**: `mvn -pl fleet-service -am test -Dtest='Notification*Test' -Dsurefire.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement** the migration and classes.
- [ ] **Step 4: Run, expect PASS. Commit** `feat(fleet): store dispatcher notifications`

### Task 2: Create notifications on ride start and completion (fleet-service)

**Files:**
- Modify: `fleet-service/src/main/java/com/livetracking/fleet/ride/DriverRideService.java`
- Test: `fleet-service/src/test/java/com/livetracking/fleet/ride/DriverRideServiceTest.java`, `fleet-service/src/test/java/com/livetracking/fleet/ride/RideCompletedListenerIT.java` (extend)

**Interfaces:**
- Consumes: `NotificationService.rideStarted(Ride)`, `rideCompleted(Ride)` (Task 1).

Call `notificationService.rideStarted(ride)` in `doStart` right after `saveAndFlush`, and `notificationService.rideCompleted(ride)` in `complete` right after `save`, both inside the existing transaction and after every existing check.

- [ ] **Step 1: Failing tests**:
  - `DriverRideServiceTest`: `startCreatesARideStartedNotification` (verify `rideStarted` called with the started ride); `startRejectedBecauseTruckIsBusyCreatesNoNotification` (`verifyNoInteractions(notificationService)`); `completeCreatesARideCompletedNotification`; `completeOfARideNotInProgressCreatesNoNotification`.
  - `RideCompletedListenerIT`: `repeatedCompletionCreatesOneNotification` — start a ride, deliver `ride.completed` twice → exactly one `RIDE_COMPLETED` row in `notifications`; and `completionPublishesNotificationCreated` — a test queue bound to `notification.created` receives a `NotificationCreatedEvent` whose `notification.rideId` is the ride.
- [ ] **Step 2: Run, expect FAIL**: `mvn -pl fleet-service -am verify -Dtest=DriverRideServiceTest -Dit.test=RideCompletedListenerIT -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run, expect PASS; then the whole module**: `mvn -pl fleet-service -am verify`
- [ ] **Step 5: Commit** `feat(fleet): notify the dispatcher when rides start and complete`

### Task 3: Relay notifications live (tracking-service)

**Files:**
- Modify: `tracking-service/src/main/java/com/livetracking/tracking/messaging/RabbitConfig.java`, `TrackingEventListener.java`
- Modify: `tracking-service/src/main/java/com/livetracking/tracking/security/StompSecurityConfiguration.java`
- Test: `tracking-service/src/test/java/com/livetracking/tracking/security/JwtStompInterceptorTest.java`, create `tracking-service/src/test/java/com/livetracking/tracking/messaging/NotificationRelayTest.java`

**Interfaces:**
- Produces: durable queue `Queues.TRACKING_NOTIFICATION_CREATED` bound to `Events.NOTIFICATION_CREATED` on `Events.EXCHANGE`; listener `void onNotificationCreated(NotificationCreatedEvent event)` that calls `SimpMessagingTemplate.convertAndSend(Topics.NOTIFICATIONS, event.notification())` (ignores a null event or null notification).

- [ ] **Step 1: Failing tests**:
  - `JwtStompInterceptorTest`: `dispatcherMaySubscribeToNotifications`; `driverIsRefusedNotifications` (same style as the existing `/topic/positions` cases).
  - `NotificationRelayTest` (Mockito): the listener sends the event's notification to `/topic/notifications`; a null notification sends nothing.
- [ ] **Step 2: Run, expect FAIL**: `mvn -pl tracking-service -am test -Dtest='JwtStompInterceptorTest,NotificationRelayTest' -Dsurefire.failIfNoSpecifiedTests=false`
- [ ] **Step 3: Implement**: in the SUBSCRIBE rule, add `if (dispatcher && Topics.NOTIFICATIONS.equals(destination)) return;` next to the positions rule.
- [ ] **Step 4: Run, expect PASS; then** `mvn -pl tracking-service -am verify`.
- [ ] **Step 5: Commit** `feat(tracking): relay ride notifications to dispatchers`

### Task 4: Frontend notification data and connection

**Files:**
- Create: `frontend/src/features/notifications/notificationsApi.ts`, `notificationConnection.ts`, `timeAgo.ts`
- Test: `frontend/src/features/notifications/notificationConnection.test.ts`, `timeAgo.test.ts`, `notificationsApi.test.ts`

**Interfaces:**
- Produces:
  - `NOTIFICATIONS_KEY = ['notifications'] as const`; `useNotifications()` (GET `/api/notifications`); `useMarkRead()` (POST `/api/notifications/{id}/read`, then updates the cached item to `read: true` and decrements `unreadCount` if it was unread); `useMarkAllRead()` (POST read-all, then all `read: true`, `unreadCount: 0`).
  - `addLiveNotification(queryClient: QueryClient, n: NotificationResponse): boolean` — puts `n` first in the cached list (keeps at most 50) and increments `unreadCount`; returns false and changes nothing if an item with the same id is already cached.
  - `startNotificationConnection(session: Session, onNotification: (n: NotificationResponse) => void, factory?: StompFactory): () => void` — like `startLiveConnection` in `features/live/stompConnection.ts` (reuse its `StompFactory` type), subscribing only to `topics.notifications`; malformed bodies are ignored.
  - `timeAgo(iso: string, now: Date): string` — `"just now"` (< 1 min), `"N min ago"`, `"N h ago"`, `"N d ago"`.

- [ ] **Step 1: Failing tests**: connection subscribes to `/topic/notifications` with the bearer header and forwards a parsed notification; ignores malformed JSON; `addLiveNotification` dedupes by id and caps at 50; mark-read hooks update the cache; `timeAgo` for 30 s, 3 min, 2 h, 3 d.
- [ ] **Step 2: Run, expect FAIL**: `cd frontend && npx vitest run src/features/notifications`
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run, expect PASS. Commit** `feat(frontend): notification queries and live connection`

### Task 5: Notification bell, cards and toast

**Files:**
- Modify: `frontend/src/features/notifications/NotificationBell.tsx`
- Create: `frontend/src/features/notifications/NotificationCard.tsx`, `NotificationToast.tsx`, `useNotificationFeed.ts`
- Test: `frontend/src/features/notifications/NotificationBell.test.tsx`

**Interfaces:**
- Consumes: Task 4 exports.
- Produces: `NotificationBell()` — `IconButton` (aria-label `"Notifications"`) with a `Badge` of `unreadCount`; a `Popover` listing `NotificationCard`s, header "Notifications" with a "Mark all read" button, empty text. `useNotificationFeed()` opens the connection for the dispatcher session (via `getSession()`), calls `addLiveNotification`, and exposes the latest new notification for `NotificationToast` (MUI `Snackbar`, `anchorOrigin={{ vertical: 'top', horizontal: 'right' }}`, `autoHideDuration={5000}`). `NotificationCard({ notification, onOpen })` — phone-style: rounded card, type icon (`PlayArrow` for started, `Flag` for completed), bold title, body, `timeAgo`, unread background highlight.
- Opening a card or the toast: `markRead` then navigate — `RIDE_STARTED` → `/map?vehicle={vehicleId}`; `RIDE_COMPLETED` → `/rides?view={rideId}`; close the popover.

- [ ] **Step 1: Failing tests** (mock `fetch`; inject a fake STOMP factory or mock `startNotificationConnection`): badge shows 2 from the API; a live notification raises it to 3 and shows a toast with its title; opening the popover lists bodies and relative times; clicking a RIDE_COMPLETED card POSTs `/read` and navigates to `/rides?view=r1` (assert with a `MemoryRouter` + location probe); "Mark all read" POSTs read-all and hides the badge; empty list shows "No notifications yet.".
- [ ] **Step 2: Run, expect FAIL**: `cd frontend && npx vitest run src/features/notifications/NotificationBell.test.tsx`
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run, expect PASS. Commit** `feat(frontend): notification bell with cards and toast`

### Task 6: Open the ride from a notification

**Files:**
- Modify: `frontend/src/pages/MapPage.tsx`, `frontend/src/pages/RidesPage.tsx`
- Test: `frontend/src/pages/MapPage.test.tsx`, `frontend/src/features/rides/RidesPage.test.tsx`

Read the URL with `useSearchParams`:
- `MapPage`: a `vehicle` param selects that vehicle and locks the camera (as clicking it does), applied whenever the param changes, then the param is removed (`replace: true`) so later clicks behave normally. A vehicle id not in the list is ignored.
- `RidesPage`: a `view` param opens `RideViewDialog` for that ride once the rides list contains it (search `useRides()` data for "All"); closing the dialog removes the param. An id not in the list is ignored.

- [ ] **Step 1: Failing tests**: `MapPage` rendered at `/map?vehicle=v1` shows v1's card with the "Unlock" button; `/map?vehicle=unknown` shows no selection. `RidesPage` at `/rides?view=r3` (a completed ride in the list) opens the dialog with "Sibiu → Alba Iulia"; Close removes it.
- [ ] **Step 2: Run, expect FAIL**: `cd frontend && npx vitest run src/pages/MapPage.test.tsx src/features/rides/RidesPage.test.tsx`
- [ ] **Step 3: Implement** (tests that render these pages need a router; existing tests may need `MemoryRouter`).
- [ ] **Step 4: Run all frontend checks, expect PASS**: `npx vitest run && npm run lint && npm run build`
- [ ] **Step 5: Commit** `feat(frontend): open rides from notifications`
