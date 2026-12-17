package com.livetracking.fleet.route;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.UpstreamException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Computes driving routes by calling the Mapbox Directions API.
 *
 * <p>Needs the Mapbox access token from the {@code MAPBOX_TOKEN} environment variable (property
 * {@code mapbox.token}); without it every lookup fails with an {@link UpstreamException}. The API base URL comes
 * from {@code mapbox.directions-url} (default {@code https://api.mapbox.com}). Used by {@code RideService} when
 * a dispatcher plans or moves a ride.
 */
@Component
public class RouteClient {

    /** Message used when Mapbox answers with an error status or cannot be reached. */
    private static final String ROUTE_UNREACHABLE = "The route service could not be reached.";

    /** Message used when Mapbox has no usable route between the two points. */
    private static final String NO_ROUTE = "No route could be found between these points.";

    /** Message used when no Mapbox token is configured. */
    private static final String NO_TOKEN = "The Mapbox token is not configured.";

    /** HTTP client bound to the Mapbox base URL. */
    private final RestClient restClient;

    /** Mapbox access token, trimmed; empty when not configured. */
    private final String token;

    /**
     * Builds the client against Mapbox.
     *
     * @param builder Spring's {@link RestClient.Builder}; a base URL is applied to it
     * @param directionsUrl base URL of the Directions API, from {@code mapbox.directions-url}
     * @param token Mapbox access token from {@code MAPBOX_TOKEN}; null or blank means "not configured" and makes
     *     {@link #route(Place, Place)} fail
     */
    public RouteClient(
            RestClient.Builder builder,
            @Value("${mapbox.directions-url}") String directionsUrl,
            @Value("${mapbox.token:}") String token) {
        this.restClient = builder.baseUrl(directionsUrl).build();
        this.token = token == null ? "" : token.trim();
    }

    /**
     * Asks Mapbox for the driving route between two places.
     *
     * @param origin start place; must not be null
     * @param destination end place; must not be null and must differ from {@code origin} in coordinates
     * @return the route geometry, length in metres and duration in seconds
     * @throws UpstreamException when no Mapbox token is configured, or Mapbox answers with an error status or
     *     cannot be reached (mapped to HTTP 502)
     * @throws ConflictException when origin and destination have identical coordinates, or Mapbox returns no
     *     route or a malformed geometry (mapped to HTTP 409)
     */
    public Route route(Place origin, Place destination) {
        if (token.isBlank()) {
            throw new UpstreamException(NO_TOKEN);
        }
        if (Double.compare(origin.lat(), destination.lat()) == 0
                && Double.compare(origin.lon(), destination.lon()) == 0) {
            throw new ConflictException(NO_ROUTE);
        }

        String coords = origin.lon() + "," + origin.lat() + ";" + destination.lon() + "," + destination.lat();
        DirectionsResponse body;
        try {
            body = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/directions/v5/mapbox/driving/" + coords)
                            .queryParam("geometries", "geojson")
                            .queryParam("overview", "full")
                            .queryParam("access_token", token)
                            .build())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new UpstreamException(ROUTE_UNREACHABLE);
                    })
                    .body(DirectionsResponse.class);
        } catch (RestClientException ex) {
            throw new UpstreamException(ROUTE_UNREACHABLE);
        }

        if (body == null || body.routes() == null || body.routes().isEmpty()) {
            throw new ConflictException(NO_ROUTE);
        }
        DirectionsRoute first = body.routes().getFirst();
        if (first.geometry() == null
                || first.geometry().coordinates() == null
                || first.geometry().coordinates().size() < 2) {
            throw new ConflictException(NO_ROUTE);
        }

        List<LatLon> points = first.geometry().coordinates().stream()
                .map(pair -> {
                    if (pair == null || pair.size() < 2) {
                        throw new ConflictException(NO_ROUTE);
                    }
                    return new LatLon(pair.get(1), pair.get(0));
                })
                .toList();

        return new Route(points, first.distance(), first.duration());
    }

    /**
     * Mapbox Directions response body, reduced to the fields used.
     *
     * @param routes candidate routes, best first; may be null or empty when none was found
     */
    private record DirectionsResponse(List<DirectionsRoute> routes) {}

    /**
     * One Mapbox route.
     *
     * @param geometry GeoJSON line of the route
     * @param distance length in metres
     * @param duration driving time in seconds
     */
    private record DirectionsRoute(Geometry geometry, double distance, double duration) {}

    /**
     * GeoJSON line geometry.
     *
     * @param coordinates points as {@code [longitude, latitude]} pairs, in travel order
     */
    private record Geometry(List<List<Double>> coordinates) {}
}
