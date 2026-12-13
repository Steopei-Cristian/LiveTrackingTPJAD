package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.RideResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rides")
public class DriverRideController {

    private final DriverRideService driverRideService;

    public DriverRideController(DriverRideService driverRideService) {
        this.driverRideService = driverRideService;
    }

    @GetMapping("/current")
    public RideResponse current(JwtAuthenticationToken auth) {
        return driverRideService.current(UUID.fromString(auth.getName()));
    }

    @GetMapping("/history")
    public List<RideResponse> history(JwtAuthenticationToken auth) {
        return driverRideService.history(UUID.fromString(auth.getName()));
    }

    @PostMapping("/{id}/start")
    public RideResponse start(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return driverRideService.start(id, UUID.fromString(auth.getName()));
    }
}
