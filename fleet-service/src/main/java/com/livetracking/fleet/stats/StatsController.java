package com.livetracking.fleet.stats;

import com.livetracking.contracts.api.fleet.StatsResponse;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for ride and distance statistics under {@code /api/stats}.
 *
 * <p>{@code GET /api/stats} is restricted to the {@code DISPATCHER} role and {@code GET /api/stats/me} to the
 * {@code DRIVER} role, by {@code SecurityConfig}. Work is delegated to {@link StatsService}. Dates are ISO
 * {@code yyyy-MM-dd} calendar days; a malformed date gives HTTP 400.
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    /** Business logic behind the endpoints. */
    private final StatsService statsService;

    /**
     * Creates the controller.
     *
     * @param statsService service that computes the statistics; must not be null
     */
    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    /**
     * {@code GET /api/stats}: statistics for the whole fleet, or for one driver.
     *
     * @param from first day of the period (inclusive), optional; defaults to the day of the first completed ride
     * @param to last day of the period (inclusive), optional; defaults to today
     * @param driverId optional query parameter {@code driverId}; when given, only that driver's rides are counted
     *     and the per-truck and per-driver tables are left empty
     * @return the statistics for the period
     * @throws com.livetracking.fleet.common.BadRequestException when {@code from} is after {@code to} (HTTP 400)
     * @throws com.livetracking.fleet.common.NotFoundException when {@code driverId} matches no driver (HTTP 404)
     */
    @GetMapping
    public StatsResponse fleet(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID driverId) {
        return statsService.fleetStats(from, to, driverId);
    }

    /**
     * {@code GET /api/stats/me}: statistics for the logged-in driver.
     *
     * @param from first day of the period (inclusive), optional; defaults to the driver's first completed ride
     * @param to last day of the period (inclusive), optional; defaults to today
     * @param auth the authenticated JWT; its name is the auth user id as a UUID
     * @return the driver's statistics for the period, without per-truck and per-driver tables
     * @throws com.livetracking.fleet.common.ForbiddenException when the caller has no driver profile (HTTP 403)
     * @throws com.livetracking.fleet.common.BadRequestException when {@code from} is after {@code to} (HTTP 400)
     */
    @GetMapping("/me")
    public StatsResponse mine(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            JwtAuthenticationToken auth) {
        return statsService.driverStats(UUID.fromString(auth.getName()), from, to);
    }
}
