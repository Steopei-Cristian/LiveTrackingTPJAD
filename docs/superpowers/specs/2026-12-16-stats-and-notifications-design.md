# Statistics dashboards and ride notifications: design

Date: 2026-12-16
Status: agreed in brainstorming, pending written review
Builds on: [the truck tracking design](2026-12-13-truck-tracking-design.md)

## 1. Purpose

Two features on top of the running app:

- **Statistics dashboards.** The dispatcher sees statistics for the whole fleet
  and for any one driver. A driver sees their own.
- **Ride notifications.** The dispatcher is told when a driver starts a ride and
  when a ride is completed, through a notification bell with phone-style
  notification cards.

Success means: the dispatcher opens Dashboard, switches between Last 7 days,
Last 30 days, All time and a custom range and every figure and chart follows;
picks a driver and sees only that driver's figures; a driver sees their own
figures; while a ride is driven the dispatcher gets a "Ride started" and later a
"Ride completed" notification live, and still finds both in the bell after
logging in later.

The two features are independent and can be built in parallel.

## 2. Decisions

| Question | Decision |
|---|---|
| Which statistics | Ride counts, distance, trucks. No time or speed statistics. |
| Why no speed | The simulator drives each ride at one constant speed: the planned average × the speed factor (10). Speed and time figures would only repeat the plan. |
| Where statistics are computed | `fleet-service`, which owns rides. No new service. |
| Distance | Distance actually driven, measured by PostGIS in `tracking-service` from the ride's GPS points, on request. |
| Period | Last 7 days, Last 30 days, All time, or a custom range picked on a calendar. |
| Who creates notifications | `fleet-service`, in the same transaction that starts or completes the ride. |
| Who pushes them live | `tracking-service`, over its existing STOMP endpoint `/ws`. |
| Storage | Stored with read/unread state; missed notifications are there at next login. |
| Read state | One shared list. There is a single dispatcher account. |
| Clicking a notification | Marks it read and opens the ride. |

## 3. Statistics

### 3.1 Endpoints (`fleet-service`)

| Endpoint | Role | Behaviour |
|---|---|---|
| `GET /api/stats?from=&to=&driverId=` | dispatcher | Whole fleet, or one driver when `driverId` is given. |
| `GET /api/stats/me?from=&to=` | driver | The logged-in driver, found by `findByUserId(sub)` as for the current ride. |

- `from` and `to` are ISO dates (`2026-12-16`), both inclusive, in the
  `Europe/Bucharest` time zone. Each is optional: no `from` means from the
  first completed ride; no `to` means today. Neither means all time.
- `from` after `to` → 400 "The start date must be on or before the end date."
- A malformed date → 400 with the shared error shape.
- Unknown `driverId` → 404 "Driver not found."
- A DRIVER account without a driver record calling `/me` → 403 "This account is
  not a driver.", as for the current ride.
- The gateway's fleet route gains `/api/stats/**`.

### 3.2 What counts

- **Completed rides and distance:** rides with status `COMPLETED` whose
  `completed_at` falls inside the period, converted to `Europe/Bucharest` dates.
- **In progress and planned:** current counts, ignoring the period, because
  those rides have no completion date. The screen labels them "now".
- For one driver, every figure is limited to rides with that `driver_id`.
- **Distance driven** of a ride: from `tracking-service` (3.4). A ride with
  fewer than 2 GPS points counts its planned `distance_m`.
- If `tracking-service` cannot be reached, every ride counts its planned
  distance and the response has `distanceMeasured: false`.
- **Average per ride:** total km ÷ completed rides; 0 when there are none.
- Km values are rounded to one decimal in the response.

### 3.3 Response

```json
{
  "from": "2026-12-10",
  "to": "2026-12-16",
  "rides": { "completed": 12, "inProgress": 1, "planned": 2 },
  "distance": { "totalKm": 412.6, "averageKmPerRide": 34.4 },
  "distanceMeasured": true,
  "perDay": [ { "date": "2026-12-10", "completedRides": 0, "km": 0.0 } ],
  "perTruck": [ { "vehicleId": "…", "plate": "CJ-01-TRK", "rides": 5, "km": 217.0 } ],
  "perDriver": [ { "driverId": "…", "name": "Andrei Pop", "rides": 7, "km": 260.3 } ]
}
```

- `from` and `to` echo the period actually used. For all time with no
  completed rides, both are today.
- `perDay` has one entry for every day from `from` to `to`, oldest first,
  including days with nothing, so charts have no gaps.
- `perTruck` and `perDriver` are filled only in the dispatcher's fleet-wide
  view, sorted by km, highest first. They list only trucks and drivers with at
  least one completed ride in the period. They are empty arrays for one driver
  and for `/me`.
- A ride whose truck or driver was deleted counts in the totals and per day; it
  is left out of `perTruck` or `perDriver`.

### 3.4 Distance driven (`tracking-service`)

`POST /internal/rides/driven-distance`, internal, not routed by the gateway.

- Body: `{ "rideIds": ["…", "…"] }`. Response: `[{ "rideId": "…", "drivenM": 8119.3 }]`,
  one entry for each ride with at least 2 points; rides with fewer are left out.
- Query:

  ```sql
  SELECT ride_id,
         ST_Length(ST_MakeLine(location::geometry ORDER BY recorded_at, id)::geography) AS driven_m
  FROM ride_points
  WHERE ride_id = ANY(:ids)
  GROUP BY ride_id
  HAVING count(*) >= 2
  ```

- It is computed on request, not when the ride completes: the last GPS point
  and `ride.completed` travel on different queues, so the last point can arrive
  after the completion.
- An empty `rideIds` returns an empty list without querying.
- `fleet-service` calls it with the ids of the period's completed rides, using
  the same internal HTTP client style as the nearest-truck lookup.

## 4. Notifications

### 4.1 Data (`fleet_db`)

New table `notifications`:

| Column | Type | Notes |
|---|---|---|
| `id` | UUID | primary key |
| `type` | VARCHAR(30) | `RIDE_STARTED` or `RIDE_COMPLETED` |
| `ride_id` | UUID | not a foreign key, so deleting a ride keeps its notifications |
| `vehicle_id` | UUID | nullable; used to open the live map on that truck |
| `title` | VARCHAR(100) | "Ride started" or "Ride completed" |
| `body` | VARCHAR(500) | "Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști" |
| `created_at` | TIMESTAMPTZ | |
| `read_at` | TIMESTAMPTZ | null while unread |

Index on `created_at`. The body is written once, when the notification is
created, so it keeps the names as they were.

### 4.2 Creation

- **Ride started:** in `DriverRideService.doStart`, inside the start
  transaction, after the ride is saved.
- **Ride completed:** in `DriverRideService.complete`, after its checks (unknown
  ride, ride not `IN_PROGRESS`) and after the ride is saved. A repeated or late
  `ride.completed` therefore creates nothing.
- The body joins driver name, truck plate and `origin label → destination label`
  with " · ". A missing driver or truck is left out of the body.
- After saving the row, `fleet-service` publishes a Spring application event;
  a `@TransactionalEventListener(phase = AFTER_COMMIT)` sends
  `notification.created` to RabbitMQ, the same way `ride.started` is sent. A
  rolled-back start leaves no row and sends nothing.

### 4.3 Event

| Routing key | Publisher | Consumers | Payload |
|---|---|---|---|
| `notification.created` | fleet | tracking | the notification as in 4.5 |

- `contracts`: `Events.NOTIFICATION_CREATED`, record
  `NotificationCreatedEvent`, queue `Queues.TRACKING_NOTIFICATION_CREATED`
  (`tracking.notification.created`), durable, declared and bound by
  `tracking-service`.

### 4.4 Live push (`tracking-service`)

- A listener on `tracking.notification.created` sends the payload unchanged to
  `/topic/notifications` (`Topics.NOTIFICATIONS`).
- Only a DISPATCHER may subscribe to `/topic/notifications`, checked in the same
  STOMP interceptor rule as `/topic/positions`. A DRIVER is refused.
- If `tracking-service` is down, the notification is still stored and appears in
  the bell at the next page load.

### 4.5 Endpoints (`fleet-service`, dispatcher only)

| Endpoint | Behaviour |
|---|---|
| `GET /api/notifications` | The 50 newest notifications, newest first, and the unread count over all of them. |
| `POST /api/notifications/{id}/read` | Marks one read; unknown id → 404; already read stays as it was. Returns the notification. |
| `POST /api/notifications/read-all` | Marks every unread notification read. Returns 204. |

The gateway's fleet route gains `/api/notifications/**`.

```json
{
  "unreadCount": 2,
  "notifications": [
    {
      "id": "…",
      "type": "RIDE_COMPLETED",
      "rideId": "…",
      "vehicleId": "…",
      "title": "Ride completed",
      "body": "Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști",
      "createdAt": "2026-12-16T14:05:01Z",
      "read": false
    }
  ]
}
```

The live message on `/topic/notifications` is one notification object as above.

## 5. Frontend

### 5.1 Routes and navigation

| Route | Role | Page |
|---|---|---|
| `/dashboard` | dispatcher | Fleet dashboard |
| `/my-dashboard` | driver | Own dashboard |

Each role gets a **Dashboard** link in the top bar. The dispatcher's top bar
also gets the notification bell.

### 5.2 Dashboards

- **Period switch** at the top: Last 7 days, Last 30 days, All time, Custom
  range. Custom range shows two calendar date pickers, From and To (MUI X
  `DatePicker`, community edition; the range picker is a paid component). The
  To picker cannot be before From. The chosen period becomes `from`/`to`;
  Last 7 days is today and the 6 days before it, in local dates.
- Every total, chart and table refetches when the period or the driver changes
  (TanStack Query key includes `from`, `to` and `driverId`).
- **Totals:** completed rides, total km, average km per ride, and "now" counts
  of rides in progress and planned.
- **Charts:** completed rides per day (bars) and km per day (line), using
  `@mui/x-charts`.
- **Dispatcher only:**
  - A per-driver table (name, rides, km). Clicking a driver filters the whole
    dashboard to them; a chip "Andrei Pop ✕" shows the filter and clears it.
  - A per-truck table and bar chart (plate, rides, km), fleet-wide view only.
- When `distanceMeasured` is false: a note "Distances are planned distances;
  the driven paths could not be loaded."
- Loading shows a spinner; errors show the server message; a period with no
  rides shows zeros and empty charts, not an error.

### 5.3 Notification bell

- Bell icon with an unread badge in the dispatcher's top bar.
- The list is loaded with `GET /api/notifications` after login and kept in the
  TanStack Query cache.
- The bell opens its own STOMP connection for as long as the dispatcher is
  logged in, subscribed only to `/topic/notifications`. (The position
  connection is opened by the map pages only, so it cannot carry
  notifications on other pages.) A new notification is added to the top of the cached list,
  raises the unread count, and slides in as a toast at the top right for about
  5 seconds.
- The dropdown lists phone-style cards: an icon for the type, bold title, body,
  relative time ("3 min ago"), unread cards highlighted. A "Mark all read"
  action is at the top. An empty list says "No notifications yet."
- Clicking a card (or the toast) marks it read and opens the ride:
  - `RIDE_STARTED` → `/map?vehicle={vehicleId}`: the live map selects that truck
    and locks the camera on it.
  - `RIDE_COMPLETED` → `/rides?view={rideId}`: Rides opens that ride in the
    ride view dialog (route and driven path).
- Dependencies added: `@mui/x-charts`, `@mui/x-date-pickers`, `dayjs`.

### 5.4 Contracts

`frontend/src/contracts/` mirrors the new Java records: `StatsResponse` and its
parts, `NotificationResponse`, `NotificationListResponse`, and the
`/topic/notifications` destination.

## 6. Testing

- **fleet-service**
  - Statistics: counting by status; period boundaries, including a ride
    completed at 23:30 Bucharest time on the last day (counted) and at 00:10 the
    next day (not counted); `perDay` zero-filling; per-truck and per-driver
    totals and order; one driver's figures; `/me` resolves the driver from the
    token; the planned-distance fallback when `tracking-service` fails;
    `from` after `to` → 400; unknown driver → 404; role rules.
  - Notifications: a row is created on start and on completion; a repeated
    `ride.completed` creates no second row; a start that fails creates no row
    and publishes nothing; the list order, limit and unread count; read and
    read-all; dispatcher-only access.
- **tracking-service**
  - The driven-distance query against known points with Testcontainers PostGIS,
    including points stored out of order and a ride with a single point.
  - The notification listener sends to `/topic/notifications`.
  - STOMP: a dispatcher may subscribe to `/topic/notifications`; a driver is
    refused.
- **contracts**: JSON round trip of the new records.
- **frontend**
  - The period switch sends the right `from`/`to` and refetches; the custom
    range sends the picked dates.
  - Selecting a driver filters and the chip clears it; the driver dashboard has
    no trucks section.
  - The bell shows the unread count; a live notification raises it and shows a
    toast; clicking a card marks it read and navigates; "Mark all read" clears
    the badge.

## 7. Out of scope

- Notifications for drivers, or for events other than ride start and completion.
- Per-user read state, email or push notifications to a phone.
- Time and speed statistics.
- Exporting statistics.
