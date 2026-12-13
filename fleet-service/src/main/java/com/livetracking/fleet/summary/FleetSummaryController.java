package com.livetracking.fleet.summary;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fleet")
public class FleetSummaryController {

    private final FleetSummaryService fleetSummaryService;

    public FleetSummaryController(FleetSummaryService fleetSummaryService) {
        this.fleetSummaryService = fleetSummaryService;
    }

    @GetMapping("/summary")
    public FleetSummaryResponse summary() {
        return fleetSummaryService.summary();
    }
}
