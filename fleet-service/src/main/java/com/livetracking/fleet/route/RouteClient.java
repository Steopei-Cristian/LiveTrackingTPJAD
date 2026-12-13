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

@Component
public class RouteClient {

    private static final String ROUTE_UNREACHABLE = "The route service could not be reached.";
    private static final String NO_ROUTE = "No route could be found between these points.";
    private static final String NO_TOKEN = "The Mapbox token is not configured.";

    private final RestClient restClient;
    private final String token;

    public RouteClient(
            RestClient.Builder builder,
            @Value("${mapbox.directions-url}") String directionsUrl,
            @Value("${mapbox.token:}") String token) {
        this.restClient = builder.baseUrl(directionsUrl).build();
        this.token = token == null ? "" : token.trim();
    }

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

    private record DirectionsResponse(List<DirectionsRoute> routes) {}

    private record DirectionsRoute(Geometry geometry, double distance, double duration) {}

    private record Geometry(List<List<Double>> coordinates) {}
}
