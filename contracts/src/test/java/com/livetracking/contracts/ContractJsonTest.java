package com.livetracking.contracts;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.livetracking.contracts.api.fleet.NotificationListResponse;
import com.livetracking.contracts.api.fleet.NotificationResponse;
import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.contracts.api.fleet.StatsResponse;
import com.livetracking.contracts.api.tracking.PositionMessage;
import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import com.livetracking.contracts.internal.DrivenDistanceResponse;
import com.livetracking.contracts.event.RideStartedEvent;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Pins the JSON field names the frontend and the other services rely on. */
class ContractJsonTest {

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static final UUID VEHICLE = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private static final UUID RIDE = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID DRIVER_USER = UUID.fromString("00000000-0000-0000-0000-000000000011");

    @Test
    void positionMessageUsesTheFieldNamesFromTheSpec() {
        PositionMessage message = new PositionMessage(
                VEHICLE, null, 46.7712, 23.6236, 274, 62, Instant.parse("2026-12-13T14:02:11Z"));

        JsonNode json = mapper.valueToTree(message);

        assertThat(json.fieldNames()).toIterable().containsExactly(
                "vehicleId", "rideId", "lat", "lon", "heading", "speedKmh", "recordedAt");
        assertThat(json.get("rideId").isNull()).isTrue();
        assertThat(json.get("recordedAt").asText()).isEqualTo("2026-12-13T14:02:11Z");
    }

    @Test
    void gpsPositionEventRoundTrips() throws Exception {
        GpsPositionEvent event = new GpsPositionEvent(
                VEHICLE, RIDE, DRIVER_USER, 46.7712, 23.6236, 90, 50, Instant.parse("2026-12-13T14:02:11Z"));

        GpsPositionEvent back = mapper.readValue(mapper.writeValueAsString(event), GpsPositionEvent.class);

        assertThat(back).isEqualTo(event);
    }

    @Test
    void rideStartedEventCarriesTheRouteAsLatLonPairs() throws Exception {
        RideStartedEvent event = new RideStartedEvent(
                RIDE, VEHICLE, DRIVER_USER, List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)), 2100, 300);

        String json = mapper.writeValueAsString(event);

        assertThat(mapper.readTree(json).get("route").get(1).get("lon").asDouble()).isEqualTo(23.64);
        assertThat(mapper.readValue(json, RideStartedEvent.class)).isEqualTo(event);
    }

    @Test
    void driverTopicEndsWithTheUserId() {
        assertThat(Topics.driver(DRIVER_USER))
                .isEqualTo("/topic/drivers/00000000-0000-0000-0000-000000000011");
    }

    @Test
    void seedFilesAreValidJsonWithTheExpectedCounts() throws Exception {
        assertThat(seed("vehicles.json")).hasSize(5);
        assertThat(seed("users.json")).hasSize(4);
        assertThat(seed("drivers.json")).hasSize(3);
    }

    private JsonNode seed(String name) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/seed/" + name)) {
            return mapper.readTree(in);
        }
    }

    @Test
    void statsResponseUsesTheFieldNamesFromTheSpec() {
        StatsResponse stats = new StatsResponse(
                LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-16"),
                new StatsResponse.RideCounts(12, 1, 2),
                new StatsResponse.DistanceTotals(412.6, 34.4),
                true,
                List.of(new StatsResponse.DayStats(LocalDate.parse("2026-12-10"), 0, 0.0)),
                List.of(new StatsResponse.TruckStats(VEHICLE, "CJ-01-TRK", 5, 217.0)),
                List.of(new StatsResponse.DriverStats(DRIVER_USER, "Andrei Pop", 7, 260.3)));

        JsonNode json = mapper.valueToTree(stats);

        assertThat(json.fieldNames()).toIterable().containsExactly(
                "from", "to", "rides", "distance", "distanceMeasured", "perDay", "perTruck", "perDriver");
        assertThat(json.get("from").asText()).isEqualTo("2026-12-10");
        assertThat(json.get("rides").fieldNames()).toIterable().containsExactly("completed", "inProgress", "planned");
        assertThat(json.get("distance").fieldNames()).toIterable().containsExactly("totalKm", "averageKmPerRide");
        assertThat(json.get("perDay").get(0).fieldNames()).toIterable().containsExactly("date", "completedRides", "km");
        assertThat(json.get("perTruck").get(0).fieldNames()).toIterable().containsExactly("vehicleId", "plate", "rides", "km");
        assertThat(json.get("perDriver").get(0).fieldNames()).toIterable().containsExactly("driverId", "name", "rides", "km");
    }

    @Test
    void notificationsUseTheFieldNamesFromTheSpec() throws Exception {
        NotificationResponse notification = new NotificationResponse(
                UUID.fromString("00000000-0000-0000-0000-000000000301"), NotificationType.RIDE_COMPLETED, RIDE, VEHICLE,
                "Ride completed", "Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști",
                Instant.parse("2026-12-16T14:05:01Z"), false);

        JsonNode json = mapper.valueToTree(new NotificationListResponse(2, List.of(notification)));

        assertThat(json.fieldNames()).toIterable().containsExactly("unreadCount", "notifications");
        JsonNode item = json.get("notifications").get(0);
        assertThat(item.fieldNames()).toIterable().containsExactly(
                "id", "type", "rideId", "vehicleId", "title", "body", "createdAt", "read");
        assertThat(item.get("type").asText()).isEqualTo("RIDE_COMPLETED");
        assertThat(item.get("createdAt").asText()).isEqualTo("2026-12-16T14:05:01Z");

        NotificationCreatedEvent event = new NotificationCreatedEvent(notification);
        assertThat(mapper.readValue(mapper.writeValueAsString(event), NotificationCreatedEvent.class)).isEqualTo(event);
        assertThat(Topics.NOTIFICATIONS).isEqualTo("/topic/notifications");
    }

    @Test
    void drivenDistanceResponseUsesTheFieldNamesFromTheSpec() {
        JsonNode json = mapper.valueToTree(new DrivenDistanceResponse(RIDE, 8119.3));
        assertThat(json.fieldNames()).toIterable().containsExactly("rideId", "drivenM");
    }
}
