package com.livetracking.fleet.tracking;

import com.livetracking.contracts.internal.DrivenDistanceRequest;
import com.livetracking.contracts.internal.DrivenDistanceResponse;
import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.contracts.internal.NearestVehicleResponse;
import com.livetracking.contracts.internal.NearestVehiclesRequest;
import com.livetracking.fleet.common.UpstreamException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TrackingClient {

    private static final String TRACKING_UNREACHABLE = "The tracking service could not be reached.";
    private static final ParameterizedTypeReference<List<NearestVehicleResponse>> NEAREST_LIST =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<DrivenDistanceResponse>> DRIVEN_LIST =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public TrackingClient(RestClient.Builder builder, @Value("${services.tracking-url}") String trackingUrl) {
        this.restClient = builder.baseUrl(trackingUrl).build();
    }

    /** Orders the given trucks by distance from the point; trucks with no known position come last. */
    public List<NearestVehicleResponse> nearest(double lat, double lon, List<UUID> vehicleIds) {
        try {
            List<NearestVehicleResponse> response = restClient
                    .post()
                    .uri(InternalPaths.VEHICLES_NEAREST)
                    .body(new NearestVehiclesRequest(lat, lon, vehicleIds))
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new UpstreamException(TRACKING_UNREACHABLE);
                    })
                    .body(NEAREST_LIST);
            if (response == null) {
                throw new UpstreamException(TRACKING_UNREACHABLE);
            }
            return response;
        } catch (RestClientException ex) {
            throw new UpstreamException(TRACKING_UNREACHABLE, ex);
        }
    }

    /** Metres driven per ride id; rides with fewer than two recorded points are missing from the map. */
    public Map<UUID, Double> drivenDistances(List<UUID> rideIds) {
        if (rideIds.isEmpty()) {
            return Map.of();
        }
        try {
            List<DrivenDistanceResponse> response = restClient
                    .post()
                    .uri(InternalPaths.RIDES_DRIVEN_DISTANCE)
                    .body(new DrivenDistanceRequest(rideIds))
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new UpstreamException(TRACKING_UNREACHABLE);
                    })
                    .body(DRIVEN_LIST);
            if (response == null) {
                throw new UpstreamException(TRACKING_UNREACHABLE);
            }
            Map<UUID, Double> driven = new HashMap<>();
            response.forEach(item -> driven.put(item.rideId(), item.drivenM()));
            return driven;
        } catch (RestClientException ex) {
            throw new UpstreamException(TRACKING_UNREACHABLE, ex);
        }
    }
}
