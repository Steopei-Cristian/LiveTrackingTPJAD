package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.SuggestedVehicleResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rides")
public class RideSuggestionController {

    private final SuggestionService suggestionService;

    public RideSuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping("/{id}/suggested-vehicles")
    public List<SuggestedVehicleResponse> suggestedVehicles(@PathVariable UUID id) {
        return suggestionService.suggest(id);
    }
}
