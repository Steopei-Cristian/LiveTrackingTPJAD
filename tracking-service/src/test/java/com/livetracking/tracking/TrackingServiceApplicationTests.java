package com.livetracking.tracking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TrackingServiceApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management"));

    @MockitoBean
    JwtDecoder jwtDecoder;

    @org.springframework.beans.factory.annotation.Autowired
    JdbcTemplate jdbc;

    @org.springframework.beans.factory.annotation.Autowired
    com.livetracking.tracking.position.TrackingRepository repository;

    @org.springframework.beans.factory.annotation.Autowired
    com.livetracking.tracking.position.TrackingDataService service;

    @org.springframework.beans.factory.annotation.Autowired
    MockMvc mvc;

    @org.springframework.beans.factory.annotation.Autowired
    RabbitTemplate rabbitTemplate;

    @Test
    void contextLoads() {}

    @Test
    void storesCoordinatesInLongitudeLatitudeOrderAndOrdersNearestFirst() {
        var close = java.util.UUID.randomUUID();
        var far = java.util.UUID.randomUUID();
        var missing = java.util.UUID.randomUUID();
        var now = java.time.Instant.parse("2026-12-13T10:00:00Z");
        repository.upsertPosition(far, 46.80, 23.62, 0, 0, null, null, now);
        repository.upsertPosition(close, 46.7712, 23.6236, 0, 0, null, null, now);

        var ordered = repository.nearest(46.7712, 23.6236, java.util.List.of(far, missing, close));

        org.assertj.core.api.Assertions.assertThat(ordered).extracting(
                com.livetracking.contracts.internal.NearestVehicleResponse::vehicleId)
                .containsExactly(close, far, missing);
        org.assertj.core.api.Assertions.assertThat(ordered.get(0).distanceM()).isZero();
        org.assertj.core.api.Assertions.assertThat(ordered.get(2).distanceM()).isNull();
    }

    @Test
    void idlePositionsUpdateLatestLocationButDoNotCreateRideHistory() {
        var vehicleId = java.util.UUID.randomUUID();
        var trackedRideId = java.util.UUID.randomUUID();
        var now = java.time.Instant.parse("2026-12-13T10:00:00Z");
        service.recordPosition(new com.livetracking.contracts.event.GpsPositionEvent(
                vehicleId, null, null, 46.77, 23.62, 0, 0, now));

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM vehicle_positions WHERE vehicle_id = ?", Integer.class, vehicleId)).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM ride_points WHERE ride_id = ?", Integer.class, trackedRideId)).isZero();
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT ST_X(location::geometry) FROM vehicle_positions WHERE vehicle_id = ?", Double.class, vehicleId))
                .isEqualTo(23.62);
    }

    @Test
    void lifecycleEventsAreIdempotentAndSimulatorRestartClearsOnlyIncompleteRuns() {
        var incomplete = java.util.UUID.randomUUID();
        var complete = java.util.UUID.randomUUID();
        var vehicle = java.util.UUID.randomUUID();
        var driver = java.util.UUID.randomUUID();
        var now = java.time.Instant.parse("2026-12-13T10:00:00Z");
        service.startRide(incomplete, vehicle, driver, now);
        service.startRide(incomplete, vehicle, driver, now.plusSeconds(5));
        service.startRide(complete, vehicle, driver, now);
        service.completeRide(complete, now.plusSeconds(10));
        service.completeRide(complete, now.plusSeconds(20));
        repository.appendRidePoint(incomplete, vehicle, 46.77, 23.62, 0, 20, now);
        repository.appendRidePoint(complete, vehicle, 46.78, 23.63, 0, 20, now);

        service.simulatorStarted();

        org.assertj.core.api.Assertions.assertThat(repository.findRide(incomplete)).isEmpty();
        org.assertj.core.api.Assertions.assertThat(repository.findRide(complete)).isPresent()
                .get().extracting(com.livetracking.tracking.position.TrackedRide::completedAt)
                .isEqualTo(now.plusSeconds(10));
        org.assertj.core.api.Assertions.assertThat(repository.findRidePoints(incomplete)).isEmpty();
        org.assertj.core.api.Assertions.assertThat(repository.findRidePoints(complete)).hasSize(1);
    }

    @Test
    void returnsRidePointsOldestFirstWithLatitudeAndLongitudeCorrect() {
        var ride = java.util.UUID.randomUUID();
        var vehicle = java.util.UUID.randomUUID();
        var later = java.time.Instant.parse("2026-12-13T10:00:02Z");
        var earlier = later.minusSeconds(1);
        repository.startRide(ride, vehicle, java.util.UUID.randomUUID(), earlier);
        repository.appendRidePoint(ride, vehicle, 46.78, 23.64, 0, 20, later);
        repository.appendRidePoint(ride, vehicle, 46.77, 23.62, 90, 20, earlier);

        var points = repository.findRidePoints(ride);

        org.assertj.core.api.Assertions.assertThat(points).extracting(
                com.livetracking.contracts.api.tracking.TrackPoint::lat).containsExactly(46.77, 46.78);
        org.assertj.core.api.Assertions.assertThat(points).extracting(
                com.livetracking.contracts.api.tracking.TrackPoint::lon).containsExactly(23.62, 23.64);
    }

    @Test
    void publicTrackRequiresAuthenticationAndReturnsSharedErrorShape() throws Exception {
        mvc.perform(get("/api/tracking/rides/{id}/track", java.util.UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void driverCanReadOwnTrackButNotAnotherDriversTrack() throws Exception {
        var ride = java.util.UUID.randomUUID();
        var owner = java.util.UUID.randomUUID();
        service.startRide(ride, java.util.UUID.randomUUID(), owner, java.time.Instant.now());
        when(jwtDecoder.decode("owner-token")).thenReturn(jwt(owner, "DRIVER"));
        when(jwtDecoder.decode("other-token")).thenReturn(jwt(java.util.UUID.randomUUID(), "DRIVER"));

        mvc.perform(get("/api/tracking/rides/{id}/track", ride)
                        .header("Authorization", "Bearer owner-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideId").value(ride.toString()))
                .andExpect(jsonPath("$.points").isArray());
        mvc.perform(get("/api/tracking/rides/{id}/track", ride)
                        .header("Authorization", "Bearer other-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void leavesCorsHeadersToTheGateway() throws Exception {
        // The gateway adds Access-Control-Allow-Origin; a second copy from here makes browsers reject the response.
        var ride = java.util.UUID.randomUUID();
        service.startRide(ride, java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), java.time.Instant.now());
        when(jwtDecoder.decode("dispatcher-token")).thenReturn(jwt(java.util.UUID.randomUUID(), "DISPATCHER"));

        mvc.perform(get("/api/tracking/rides/{id}/track", ride)
                        .header("Origin", "http://localhost:3000")
                        .header("Authorization", "Bearer dispatcher-token"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void dispatcherCanReadAnyTrackAndUnknownRideIs404() throws Exception {
        var ride = java.util.UUID.randomUUID();
        service.startRide(ride, java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), java.time.Instant.now());
        when(jwtDecoder.decode("dispatcher-token")).thenReturn(jwt(java.util.UUID.randomUUID(), "DISPATCHER"));

        mvc.perform(get("/api/tracking/rides/{id}/track", ride)
                        .header("Authorization", "Bearer dispatcher-token"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/tracking/rides/{id}/track", java.util.UUID.randomUUID())
                        .header("Authorization", "Bearer dispatcher-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void internalNearestEndpointIsOpenAndAcceptsEmptyVehicleList() throws Exception {
        mvc.perform(post("/internal/vehicles/nearest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lat\":46.77,\"lon\":23.62,\"vehicleIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void drivenDistanceFollowsRecordedOrderNotInsertOrder() throws Exception {
        var ride = java.util.UUID.randomUUID();
        var vehicle = java.util.UUID.randomUUID();
        var t = java.time.Instant.parse("2026-12-13T10:00:00Z");
        repository.appendRidePoint(ride, vehicle, 46.00, 23.00, 0, 20, t);
        repository.appendRidePoint(ride, vehicle, 46.02, 23.00, 0, 20, t.plusSeconds(2));
        repository.appendRidePoint(ride, vehicle, 46.01, 23.00, 0, 20, t.plusSeconds(1));

        mvc.perform(post("/internal/rides/driven-distance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rideIds\":[\"" + ride + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].rideId").value(ride.toString()))
                .andExpect(jsonPath("$[0].drivenM").value(
                        org.hamcrest.Matchers.closeTo(2224, 5)));
    }

    @Test
    void drivenDistanceLeavesOutRidesWithFewerThanTwoPoints() throws Exception {
        var single = java.util.UUID.randomUUID();
        var unknown = java.util.UUID.randomUUID();
        repository.appendRidePoint(single, java.util.UUID.randomUUID(), 46.00, 23.00, 0, 20,
                java.time.Instant.parse("2026-12-13T10:00:00Z"));

        mvc.perform(post("/internal/rides/driven-distance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rideIds\":[\"" + single + "\",\"" + unknown + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void drivenDistanceOfNoRidesIsEmpty() throws Exception {
        mvc.perform(post("/internal/rides/driven-distance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rideIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rabbitListenersConsumeLifecycleAndVehicleEventsIdempotently() {
        var started = java.time.Instant.now();
        var doneRide = java.util.UUID.randomUUID();
        var activeRide = java.util.UUID.randomUUID();
        var vehicleId = java.util.UUID.randomUUID();
        var driverId = java.util.UUID.randomUUID();
        var completedEvent = new com.livetracking.contracts.event.RideCompletedEvent(doneRide);
        var startedDone = new com.livetracking.contracts.event.RideStartedEvent(doneRide, vehicleId, driverId,
                java.util.List.of(new com.livetracking.contracts.common.LatLon(46.77, 23.62),
                        new com.livetracking.contracts.common.LatLon(46.78, 23.63)), 100, 30);
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.RIDE_STARTED, startedDone);
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRide(doneRide)).isPresent());
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.RIDE_COMPLETED, completedEvent);
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRide(doneRide))
                        .get().extracting(com.livetracking.tracking.position.TrackedRide::completedAt).isNotNull());
        var firstCompletedAt = repository.findRide(doneRide).orElseThrow().completedAt();
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.RIDE_COMPLETED, completedEvent);
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.RIDE_COMPLETED,
                new com.livetracking.contracts.event.RideCompletedEvent(java.util.UUID.randomUUID()));
        org.awaitility.Awaitility.await().pollDelay(java.time.Duration.ofMillis(200)).atMost(java.time.Duration.ofSeconds(2))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRide(doneRide)
                        .orElseThrow().completedAt()).isEqualTo(firstCompletedAt));

        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.RIDE_STARTED,
                new com.livetracking.contracts.event.RideStartedEvent(activeRide, vehicleId, driverId,
                        startedDone.route(), 100, 30));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRide(activeRide)).isPresent());
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.GPS_POSITION,
                new com.livetracking.contracts.event.GpsPositionEvent(vehicleId, activeRide, driverId,
                        46.77, 23.62, 0, 20, started));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRidePoints(activeRide)).hasSize(1));

        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.SIMULATOR_STARTED,
                new com.livetracking.contracts.event.SimulatorStartedEvent(started));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(repository.findRide(activeRide)).isEmpty());
        org.assertj.core.api.Assertions.assertThat(repository.findRide(doneRide)).isPresent();

        service.recordPosition(new com.livetracking.contracts.event.GpsPositionEvent(
                vehicleId, null, null, 46.77, 23.62, 0, 0, started.plusSeconds(1)));
        rabbitTemplate.convertAndSend(com.livetracking.contracts.event.Events.EXCHANGE,
                com.livetracking.contracts.event.Events.VEHICLE_DELETED,
                new com.livetracking.contracts.event.VehicleDeletedEvent(vehicleId));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                .untilAsserted(() -> org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM vehicle_positions WHERE vehicle_id = ?", Integer.class, vehicleId)).isZero());
    }

    private org.springframework.security.oauth2.jwt.Jwt jwt(java.util.UUID userId, String role) {
        var now = java.time.Instant.now();
        return org.springframework.security.oauth2.jwt.Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject(userId.toString())
                .claim("role", role)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();
    }
}
