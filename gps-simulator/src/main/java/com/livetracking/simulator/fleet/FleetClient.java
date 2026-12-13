package com.livetracking.simulator.fleet;

import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FleetClient {

    private static final ParameterizedTypeReference<List<InternalVehicleResponse>> VEHICLE_LIST =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public FleetClient(RestClient.Builder builder, @Value("${services.fleet-url}") String fleetUrl) {
        this.restClient = builder.baseUrl(fleetUrl).build();
    }

    public List<InternalVehicleResponse> getVehicles() {
        List<InternalVehicleResponse> vehicles = restClient.get()
                .uri(InternalPaths.VEHICLES)
                .retrieve()
                .body(VEHICLE_LIST);
        if (vehicles == null) {
            throw new IllegalStateException("Fleet service returned an empty response body.");
        }
        return List.copyOf(vehicles);
    }
}
