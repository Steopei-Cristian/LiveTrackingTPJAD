package com.livetracking.simulator.fleet;

import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * HTTP client for fleet-service's internal API ({@code services.fleet-url}, default {@code http://localhost:8082}).
 * It is used once, at startup, to read the vehicles the simulator must drive; the internal path needs no JWT.
 */
@Component
public class FleetClient {

    /** Response type of the vehicle list, kept as a constant because generics are erased at runtime. */
    private static final ParameterizedTypeReference<List<InternalVehicleResponse>> VEHICLE_LIST =
            new ParameterizedTypeReference<>() {};

    /** Client bound to the fleet-service base URL. */
    private final RestClient restClient;

    /**
     * Creates the client.
     *
     * @param builder  Spring-provided builder, so shared HTTP settings apply; not {@code null}
     * @param fleetUrl base URL of fleet-service, from {@code services.fleet-url}; an absolute HTTP URL
     */
    public FleetClient(RestClient.Builder builder, @Value("${services.fleet-url}") String fleetUrl) {
        this.restClient = builder.baseUrl(fleetUrl).build();
    }

    /**
     * Fetches every vehicle from fleet-service.
     *
     * @return an immutable list of vehicles with their depot coordinates; may be empty
     * @throws org.springframework.web.client.RestClientException if fleet-service is unreachable or answers with an
     *                                                            error status
     * @throws IllegalStateException                              if the response has no body
     */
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
