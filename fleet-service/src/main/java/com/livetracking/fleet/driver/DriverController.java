package com.livetracking.fleet.driver;

import com.livetracking.contracts.api.fleet.DriverCreateRequest;
import com.livetracking.contracts.api.fleet.DriverResponse;
import com.livetracking.contracts.api.fleet.DriverUpdateRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for managing drivers under {@code /api/drivers}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}; any other caller gets 403 and an
 * unauthenticated caller 401. All work is delegated to {@link DriverService}.
 */
@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    /** Business logic behind the endpoints. */
    private final DriverService driverService;

    /**
     * Creates the controller.
     *
     * @param driverService service that implements the operations; must not be null
     */
    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    /**
     * {@code GET /api/drivers}: lists all drivers.
     *
     * @return every driver ordered by name, each flagged free or busy
     */
    @GetMapping
    public List<DriverResponse> list() {
        return driverService.list();
    }

    /**
     * {@code GET /api/drivers/{id}}: returns one driver.
     *
     * @param id id of the driver, taken from the path
     * @return the driver with its free/busy flag
     * @throws com.livetracking.fleet.common.NotFoundException when no driver has that id (HTTP 404)
     */
    @GetMapping("/{id}")
    public DriverResponse get(@PathVariable UUID id) {
        return driverService.get(id);
    }

    /**
     * {@code POST /api/drivers}: creates a driver together with their login.
     *
     * @param request body with email, password (at least 8 characters), name, phone and licence number;
     *     validated ({@code @Valid}), a violation gives HTTP 400
     * @return the created driver, with HTTP 201
     * @throws com.livetracking.fleet.common.ConflictException when auth-service reports the email as taken
     *     (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when auth-service is unreachable or fails
     *     (HTTP 502)
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DriverResponse create(@Valid @RequestBody DriverCreateRequest request) {
        return driverService.create(request);
    }

    /**
     * {@code PUT /api/drivers/{id}}: replaces a driver's name, phone and licence number.
     *
     * @param id id of the driver to change, taken from the path
     * @param request new values; validated ({@code @Valid}), a violation gives HTTP 400
     * @return the updated driver
     * @throws com.livetracking.fleet.common.NotFoundException when no driver has that id (HTTP 404)
     */
    @PutMapping("/{id}")
    public DriverResponse update(@PathVariable UUID id, @Valid @RequestBody DriverUpdateRequest request) {
        return driverService.update(id, request);
    }

    /**
     * {@code DELETE /api/drivers/{id}}: deletes a driver and their login.
     *
     * @param id id of the driver to delete, taken from the path
     * @throws com.livetracking.fleet.common.NotFoundException when no driver has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when the driver is on a ride in progress (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when auth-service is unreachable or fails; the
     *     deletion is rolled back (HTTP 502)
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        driverService.delete(id);
    }
}
