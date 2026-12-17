package com.livetracking.fleet.driver;

import com.livetracking.contracts.api.fleet.DriverCreateRequest;
import com.livetracking.contracts.api.fleet.DriverResponse;
import com.livetracking.contracts.api.fleet.DriverUpdateRequest;
import com.livetracking.fleet.auth.AuthClient;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.NotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for drivers: CRUD on {@code fleet_db} kept in step with the matching logins in auth-service.
 *
 * <p>Creating a driver first creates a {@code DRIVER} login through {@link AuthClient}; deleting a driver removes
 * that login too. A driver on a ride in progress cannot be deleted. Used by {@link DriverController}, which only
 * the {@code DISPATCHER} role may call.
 */
@Service
public class DriverService {

    /** Persistence of driver profiles. */
    private final DriverRepository driverRepository;

    /** Client of auth-service for creating and deleting logins. */
    private final AuthClient authClient;

    /** Source of the busy-driver set used for the free flag and the delete guard. */
    private final Availability availability;

    /**
     * Creates the service.
     *
     * @param driverRepository driver persistence; must not be null
     * @param authClient auth-service client; must not be null
     * @param availability tells which drivers are on a ride; must not be null
     */
    public DriverService(DriverRepository driverRepository, AuthClient authClient, Availability availability) {
        this.driverRepository = driverRepository;
        this.authClient = authClient;
        this.availability = availability;
    }

    /**
     * Lists all drivers with their availability.
     *
     * @return every driver ordered by name; {@code free} is false for those on a ride in progress
     */
    @Transactional(readOnly = true)
    public List<DriverResponse> list() {
        Set<UUID> busy = availability.busyDriverIds();
        return driverRepository.findAll().stream()
                .sorted(Comparator.comparing(Driver::getName))
                .map(d -> toResponse(d, !busy.contains(d.getId())))
                .toList();
    }

    /**
     * Returns one driver with their availability.
     *
     * @param id id of the driver
     * @return the driver; {@code free} is false when on a ride in progress
     * @throws NotFoundException when no driver has that id (HTTP 404)
     */
    @Transactional(readOnly = true)
    public DriverResponse get(UUID id) {
        Driver driver = require(id);
        return toResponse(driver, !availability.busyDriverIds().contains(id));
    }

    /**
     * Creates a login in auth-service and then the driver profile that points to it.
     *
     * @param request email and initial password for the login, plus name, phone and licence number
     * @return the created driver, always free
     * @throws ConflictException when auth-service reports the email as already registered (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when auth-service fails or is unreachable, either
     *     while creating the login or while undoing it after a failed save (HTTP 502)
     * @throws RuntimeException any persistence failure from saving the driver, rethrown after the login has been
     *     removed again
     */
    public DriverResponse create(DriverCreateRequest request) {
        // Not @Transactional: the login is created in another service and cannot join a local transaction.
        UUID userId = authClient.createDriverLogin(request.email(), request.password());
        Driver driver = new Driver(UUID.randomUUID(), userId, request.name(), request.phone(), request.licenceNo());
        try {
            driverRepository.save(driver);
        } catch (RuntimeException ex) {
            // Compensate: without this the login would stay behind with no driver profile.
            authClient.deleteLogin(userId);
            throw ex;
        }
        return toResponse(driver, true);
    }

    /**
     * Replaces a driver's name, phone and licence number; the login is untouched.
     *
     * @param id id of the driver to change
     * @param request new values
     * @return the updated driver with their availability
     * @throws NotFoundException when no driver has that id (HTTP 404)
     */
    @Transactional
    public DriverResponse update(UUID id, DriverUpdateRequest request) {
        Driver driver = require(id);
        driver.update(request.name(), request.phone(), request.licenceNo());
        driverRepository.save(driver);
        return toResponse(driver, !availability.busyDriverIds().contains(id));
    }

    /**
     * Deletes a driver that is not on a ride, together with their login.
     *
     * @param id id of the driver to delete
     * @throws NotFoundException when no driver has that id (HTTP 404)
     * @throws ConflictException when the driver is on a ride in progress (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when auth-service fails or is unreachable; the
     *     transaction rolls back so the driver is kept (HTTP 502)
     */
    @Transactional
    public void delete(UUID id) {
        Driver driver = require(id);
        if (availability.busyDriverIds().contains(id)) {
            throw new ConflictException("The driver is on a ride and cannot be deleted.");
        }
        driverRepository.delete(driver);
        // Called inside the transaction on purpose: if auth-service fails, the exception rolls back the row
        // delete, so the driver is kept together with their login instead of being deleted with a login left over.
        authClient.deleteLogin(driver.getUserId());
    }

    /**
     * Loads a driver or fails; shared by the other services that need the entity.
     *
     * @param id id of the driver
     * @return the managed driver entity
     * @throws NotFoundException when no driver has that id (HTTP 404)
     */
    public Driver require(UUID id) {
        return driverRepository.findById(id).orElseThrow(() -> new NotFoundException("Driver not found."));
    }

    /**
     * Maps a driver to its API representation.
     *
     * @param driver the entity to convert
     * @param free whether the driver is not on a ride in progress
     * @return the response record
     */
    private static DriverResponse toResponse(Driver driver, boolean free) {
        return new DriverResponse(
                driver.getId(), driver.getUserId(), driver.getName(), driver.getPhone(), driver.getLicenceNo(), free);
    }
}
