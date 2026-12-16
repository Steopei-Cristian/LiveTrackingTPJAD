package com.livetracking.fleet.tracking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.livetracking.contracts.internal.NearestVehicleResponse;
import com.livetracking.fleet.common.UpstreamException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(TrackingClient.class)
class TrackingClientTest {

    private static final String NEAREST_URL = "http://localhost:8083/internal/vehicles/nearest";

    private static final String DRIVEN_URL = "http://localhost:8083/internal/rides/driven-distance";

    @Autowired
    private TrackingClient trackingClient;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void postsThePointAndIdsAndReturnsTheOrder() {
        UUID near = UUID.randomUUID();
        UUID unknown = UUID.randomUUID();
        server.expect(requestTo(NEAREST_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.lat").value(46.77))
                .andExpect(jsonPath("$.lon").value(23.62))
                .andExpect(jsonPath("$.vehicleIds[0]").value(unknown.toString()))
                .andExpect(jsonPath("$.vehicleIds[1]").value(near.toString()))
                .andRespond(withSuccess("""
                        [{"vehicleId":"%s","distanceM":1200.5},{"vehicleId":"%s","distanceM":null}]
                        """.formatted(near, unknown), MediaType.APPLICATION_JSON));

        List<NearestVehicleResponse> result = trackingClient.nearest(46.77, 23.62, List.of(unknown, near));

        assertThat(result).containsExactly(
                new NearestVehicleResponse(near, 1200.5),
                new NearestVehicleResponse(unknown, null));
        server.verify();
    }

    @Test
    void turnsA500IntoAnUpstreamError() {
        server.expect(requestTo(NEAREST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThatThrownBy(() -> trackingClient.nearest(46.77, 23.62, List.of(UUID.randomUUID())))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The tracking service could not be reached.");
        server.verify();
    }

    @Test
    void turnsAnEmptyBodyIntoAnUpstreamError() {
        server.expect(requestTo(NEAREST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        assertThatThrownBy(() -> trackingClient.nearest(46.77, 23.62, List.of(UUID.randomUUID())))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The tracking service could not be reached.");
        server.verify();
    }

    @Test
    void drivenDistancesMapsTheResponseByRide() {
        UUID r1 = UUID.randomUUID();
        UUID r2 = UUID.randomUUID();
        server.expect(requestTo(DRIVEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.rideIds[0]").value(r1.toString()))
                .andExpect(jsonPath("$.rideIds[1]").value(r2.toString()))
                .andRespond(withSuccess("""
                        [{"rideId":"%s","drivenM":8119.3}]
                        """.formatted(r1), MediaType.APPLICATION_JSON));

        Map<UUID, Double> result = trackingClient.drivenDistances(List.of(r1, r2));

        assertThat(result).containsExactlyEntriesOf(Map.of(r1, 8119.3));
        server.verify();
    }

    @Test
    void drivenDistancesThrowsUpstreamOnServerError() {
        server.expect(requestTo(DRIVEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThatThrownBy(() -> trackingClient.drivenDistances(List.of(UUID.randomUUID())))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The tracking service could not be reached.");
        server.verify();
    }

    @Test
    void drivenDistancesOfNoRidesSendsNoRequest() {
        assertThat(trackingClient.drivenDistances(List.of())).isEmpty();
        server.verify();
    }
}
