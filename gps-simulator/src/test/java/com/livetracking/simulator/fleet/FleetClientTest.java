package com.livetracking.simulator.fleet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class FleetClientTest {

    @Test
    void mapsTheInternalVehicleListContract() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        FleetClient client = new FleetClient(builder, "http://fleet-service:8082");
        server.expect(requestTo("http://fleet-service:8082/internal/vehicles"))
                .andRespond(withSuccess("""
                        [{"vehicleId":"00000000-0000-0000-0000-000000000101","depotLat":46.77,"depotLon":23.62}]
                        """, MediaType.APPLICATION_JSON));

        var vehicles = client.getVehicles();

        assertThat(vehicles).hasSize(1);
        assertThat(vehicles.get(0).vehicleId().toString()).endsWith("0101");
        assertThat(vehicles.get(0).depotLat()).isEqualTo(46.77);
        assertThat(vehicles.get(0).depotLon()).isEqualTo(23.62);
        server.verify();
    }
}
