package com.livetracking.contracts;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.livetracking.contracts.api.tracking.PositionMessage;
import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.RideStartedEvent;
import java.io.InputStream;
import java.time.Instant;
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
}
