package com.livetracking.fleet.summary;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for the dashboard's fleet counters under {@code /api/fleet}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}. Work is delegated to
 * {@link FleetSummaryService}.
 */
@RestController
@RequestMapping("/api/fleet")
public class FleetSummaryController {

    /** Business logic behind the endpoint. */
    private final FleetSummaryService fleetSummaryService;

    /**
     * Creates the controller.
     *
     * @param fleetSummaryService service that computes the counters; must not be null
     */
    public FleetSummaryController(FleetSummaryService fleetSummaryService) {
        this.fleetSummaryService = fleetSummaryService;
    }

    /**
     * {@code GET /api/fleet/summary}: returns how many vehicles, drivers and rides there are, and how many are free.
     *
     * @return totals and free counts for vehicles and drivers, and ride counts per status
     */
    @GetMapping("/summary")
    public FleetSummaryResponse summary() {
        return fleetSummaryService.summary();
    }
}
