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

/**
 * HTTP client for the internal endpoints of tracking-service, which owns the GPS positions.
 *
 * <p>fleet-service asks it which trucks are nearest to a point (ride suggestions) and how far rides were actually
 * driven (statistics). Its base URL comes from {@code services.tracking-url}; the endpoints are internal and
 * unauthenticated, and the gateway never routes them.
 */
@Component
public class TrackingClient {

    /** Message of every {@link UpstreamException} raised when tracking-service fails or cannot be reached. */
    private static final String TRACKING_UNREACHABLE = "The tracking service could not be reached.";

    /** Response type of the nearest-vehicles call, needed because of generic erasure. */
    private static final ParameterizedTypeReference<List<NearestVehicleResponse>> NEAREST_LIST =
            new ParameterizedTypeReference<>() {};

    /** Response type of the driven-distance call, needed because of generic erasure. */
    private static final ParameterizedTypeReference<List<DrivenDistanceResponse>> DRIVEN_LIST =
            new ParameterizedTypeReference<>() {};

    /** HTTP client bound to the tracking-service base URL. */
    private final RestClient restClient;

    /**
     * Builds the client against tracking-service.
     *
     * @param builder Spring's {@link RestClient.Builder}; a base URL is applied to it
     * @param trackingUrl base URL of tracking-service, from {@code services.tracking-url}; must be non-blank
     */
    public TrackingClient(RestClient.Builder builder, @Value("${services.tracking-url}") String trackingUrl) {
        this.restClient = builder.baseUrl(trackingUrl).build();
    }

    /**
     * Orders the given trucks by distance from a point; trucks with no known position come last.
     *
     * @param lat latitude of the reference point in degrees
     * @param lon longitude of the reference point in degrees
     * @param vehicleIds ids of the trucks to order; must not be null
     * @return the trucks nearest first, each with its distance in metres (null when its position is unknown)
     * @throws UpstreamException when tracking-service answers 5xx, is unreachable, or returns no body (mapped to
     *     HTTP 502)
     */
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

    /**
     * Asks for the distance actually driven on each ride, measured from the recorded GPS points.
     *
     * @param rideIds ids of the rides to measure; must not be null; an empty list returns an empty map without a
     *     remote call
     * @return metres driven per ride id; rides with fewer than two recorded points are missing from the map
     * @throws UpstreamException when tracking-service answers 5xx, is unreachable, or returns no body (mapped to
     *     HTTP 502)
     */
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
