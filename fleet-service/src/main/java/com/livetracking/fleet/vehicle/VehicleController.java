package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.api.fleet.VehicleRequest;
import com.livetracking.contracts.api.fleet.VehicleResponse;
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
 * REST API for managing the vehicle fleet under {@code /api/vehicles}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}; any other caller gets 403 and an
 * unauthenticated caller 401. All work is delegated to {@link VehicleService}.
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    /** Business logic behind the endpoints. */
    private final VehicleService vehicleService;

    /**
     * Creates the controller.
     *
     * @param vehicleService service that implements the operations; must not be null
     */
    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    /**
     * {@code GET /api/vehicles}: lists all vehicles.
     *
     * @return every vehicle ordered by plate, each flagged free or busy
     */
    @GetMapping
    public List<VehicleResponse> list() {
        return vehicleService.list();
    }

    /**
     * {@code GET /api/vehicles/{id}}: returns one vehicle.
     *
     * @param id id of the vehicle, taken from the path
     * @return the vehicle with its free/busy flag
     * @throws com.livetracking.fleet.common.NotFoundException when no vehicle has that id (HTTP 404)
     */
    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable UUID id) {
        return vehicleService.get(id);
    }

    /**
     * {@code POST /api/vehicles}: creates a vehicle.
     *
     * @param request body with plate, model and depot coordinates; validated ({@code @Valid}), a violation gives
     *     HTTP 400
     * @return the created vehicle, with HTTP 201
     * @throws com.livetracking.fleet.common.ConflictException when the plate is already used (HTTP 409)
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        return vehicleService.create(request);
    }

    /**
     * {@code PUT /api/vehicles/{id}}: replaces a vehicle's plate, model and depot.
     *
     * @param id id of the vehicle to change, taken from the path
     * @param request new values; validated ({@code @Valid}), a violation gives HTTP 400
     * @return the updated vehicle
     * @throws com.livetracking.fleet.common.NotFoundException when no vehicle has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when another vehicle already uses the plate
     *     (HTTP 409)
     */
    @PutMapping("/{id}")
    public VehicleResponse update(@PathVariable UUID id, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.update(id, request);
    }

    /**
     * {@code DELETE /api/vehicles/{id}}: deletes a vehicle.
     *
     * @param id id of the vehicle to delete, taken from the path
     * @throws com.livetracking.fleet.common.NotFoundException when no vehicle has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when the vehicle is on a ride in progress (HTTP 409)
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        vehicleService.delete(id);
    }
}
