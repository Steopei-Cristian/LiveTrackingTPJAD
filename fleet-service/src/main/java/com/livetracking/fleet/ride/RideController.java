package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.AssignmentRequest;
import com.livetracking.contracts.api.fleet.RideRequest;
import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.RideStatus;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @GetMapping
    public List<RideResponse> list(@RequestParam(required = false) RideStatus status) {
        return rideService.list(status);
    }

    @GetMapping("/{id}")
    public RideResponse get(@PathVariable UUID id) {
        return rideService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RideResponse create(@Valid @RequestBody RideRequest request) {
        return rideService.create(request);
    }

    @PutMapping("/{id}")
    public RideResponse update(@PathVariable UUID id, @Valid @RequestBody RideRequest request) {
        return rideService.update(id, request);
    }

    @PutMapping("/{id}/assignment")
    public RideResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignmentRequest request) {
        return rideService.assign(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        rideService.delete(id);
    }
}
