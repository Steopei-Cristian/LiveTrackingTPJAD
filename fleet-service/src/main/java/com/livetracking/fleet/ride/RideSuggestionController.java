package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.SuggestedVehicleResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint that proposes trucks for a ride, under {@code /api/rides}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}. Work is delegated to
 * {@link SuggestionService}, which calls tracking-service.
 */
@RestController
@RequestMapping("/api/rides")
public class RideSuggestionController {

    /** Business logic behind the endpoint. */
    private final SuggestionService suggestionService;

    /**
     * Creates the controller.
     *
     * @param suggestionService service that computes the suggestions; must not be null
     */
    public RideSuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    /**
     * {@code GET /api/rides/{id}/suggested-vehicles}: lists free trucks, nearest to the ride origin first.
     *
     * @param id id of the ride, taken from the path
     * @return free trucks with their distance in metres (null when the position is unknown)
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.UpstreamException when tracking-service fails or is unreachable
     *     (HTTP 502)
     */
    @GetMapping("/{id}/suggested-vehicles")
    public List<SuggestedVehicleResponse> suggestedVehicles(@PathVariable UUID id) {
        return suggestionService.suggest(id);
    }
}
