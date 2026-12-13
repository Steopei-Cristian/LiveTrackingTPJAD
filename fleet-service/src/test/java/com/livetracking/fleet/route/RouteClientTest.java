package com.livetracking.fleet.route;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.UpstreamException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@RestClientTest(value = RouteClient.class, properties = "mapbox.token=test-token")
class RouteClientTest {

    @Autowired
    private RouteClient routeClient;

    @Autowired
    private MockRestServiceServer server;

    private static final Place ORIGIN = new Place(46.77, 23.62, "Origin");
    private static final Place DESTINATION = new Place(46.78, 23.64, "Destination");

    @Test
    void readsPointsDistanceAndDuration() {
        server.expect(requestTo(containsString("/directions/v5/mapbox/driving/23.62,46.77;23.64,46.78")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("geometries", "geojson"))
                .andExpect(queryParam("overview", "full"))
                .andExpect(queryParam("access_token", "test-token"))
                .andRespond(withSuccess(
                        """
                        {
                          "routes": [{
                            "geometry": { "coordinates": [[23.62, 46.77], [23.64, 46.78]] },
                            "distance": 2100.5,
                            "duration": 300.2
                          }]
                        }
                        """,
                        MediaType.APPLICATION_JSON));

        Route route = routeClient.route(ORIGIN, DESTINATION);

        assertThat(route.points()).containsExactly(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64));
        assertThat(route.distanceM()).isEqualTo(2100.5);
        assertThat(route.durationS()).isEqualTo(300.2);
        server.verify();
    }

    @Test
    void sendsLongitudeBeforeLatitude() {
        server.expect(requestTo(containsString("/23.62,46.77;23.64,46.78")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        """
                        {
                          "routes": [{
                            "geometry": { "coordinates": [[23.62, 46.77], [23.64, 46.78]] },
                            "distance": 100.0,
                            "duration": 20.0
                          }]
                        }
                        """,
                        MediaType.APPLICATION_JSON));

        routeClient.route(ORIGIN, DESTINATION);

        server.verify();
    }

    @Test
    void failsWhenNoRouteIsFound() {
        server.expect(requestTo(containsString("/23.62,46.77;23.64,46.78")))
                .andRespond(withSuccess("{\"code\":\"NoRoute\",\"routes\":[]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> routeClient.route(ORIGIN, DESTINATION))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No route could be found between these points.");
        server.verify();
    }

    @Test
    void failsWhenOriginEqualsDestination() {
        assertThatThrownBy(() -> routeClient.route(ORIGIN, ORIGIN))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No route could be found between these points.");
        server.verify();
    }

    @Test
    void failsWhenMapboxIsDown() {
        server.expect(requestTo(containsString("/23.62,46.77;23.64,46.78")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> routeClient.route(ORIGIN, DESTINATION))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The route service could not be reached.");
        server.verify();
    }

    @Test
    void failsWithoutAToken() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer localServer = MockRestServiceServer.bindTo(builder).build();
        RouteClient clientWithoutToken = new RouteClient(builder, "https://api.mapbox.com", "   ");

        assertThatThrownBy(() -> clientWithoutToken.route(ORIGIN, DESTINATION))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The Mapbox token is not configured.");
        localServer.verify();
    }
}
