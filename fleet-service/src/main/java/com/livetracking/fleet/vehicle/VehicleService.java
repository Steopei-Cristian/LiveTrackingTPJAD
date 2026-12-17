package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.api.fleet.VehicleRequest;
import com.livetracking.contracts.api.fleet.VehicleResponse;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.NotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for vehicles: CRUD on {@code fleet_db} with unique plates, a free/busy flag, and lifecycle events.
 *
 * <p>Creating and deleting a vehicle raises an in-process event that {@link VehicleEvents} turns into a RabbitMQ
 * message on {@code trucks.events} after the transaction commits. A vehicle on a ride in progress cannot be
 * deleted. Used by {@link VehicleController}, which only the {@code DISPATCHER} role may call.
 */
@Service
public class VehicleService {

    /** Persistence of vehicles. */
    private final VehicleRepository vehicleRepository;

    /** Source of the busy-vehicle set used for the free flag and the delete guard. */
    private final Availability availability;

    /** Publishes in-process events that {@link VehicleEvents} forwards after commit. */
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Creates the service.
     *
     * @param vehicleRepository vehicle persistence; must not be null
     * @param availability tells which vehicles are on a ride; must not be null
     * @param eventPublisher Spring event publisher for the lifecycle events; must not be null
     */
    public VehicleService(
            VehicleRepository vehicleRepository,
            Availability availability,
            ApplicationEventPublisher eventPublisher) {
        this.vehicleRepository = vehicleRepository;
        this.availability = availability;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Lists all vehicles with their availability.
     *
     * @return every vehicle ordered by plate; {@code free} is false for those on a ride in progress
     */
    @Transactional(readOnly = true)
    public List<VehicleResponse> list() {
        Set<UUID> busy = availability.busyVehicleIds();
        return vehicleRepository.findAll().stream()
                .sorted(Comparator.comparing(Vehicle::getPlate))
                .map(v -> toResponse(v, !busy.contains(v.getId())))
                .toList();
    }

    /**
     * Returns one vehicle with its availability.
     *
     * @param id id of the vehicle
     * @return the vehicle; {@code free} is false when it is on a ride in progress
     * @throws NotFoundException when no vehicle has that id (HTTP 404)
     */
    @Transactional(readOnly = true)
    public VehicleResponse get(UUID id) {
        Vehicle vehicle = require(id);
        return toResponse(vehicle, !availability.busyVehicleIds().contains(id));
    }

    /**
     * Creates a vehicle and announces it to the other services.
     *
     * @param request plate, model and depot coordinates; the plate is normalised before the uniqueness check
     * @return the created vehicle, always free
     * @throws ConflictException when the plate already exists, whether detected by the pre-check or by the unique
     *     constraint under a concurrent insert (HTTP 409)
     */
    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        String plate = Vehicle.normalizePlate(request.plate());
        if (vehicleRepository.existsByPlate(plate)) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists.");
        }
        Vehicle vehicle = new Vehicle(UUID.randomUUID(), plate, request.model(), request.depotLat(), request.depotLon());
        try {
            vehicleRepository.saveAndFlush(vehicle);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists.");
        }
        // Delivered to RabbitMQ by VehicleEvents only after this transaction commits.
        eventPublisher.publishEvent(
                new VehicleCreatedEvent(vehicle.getId(), vehicle.getDepotLat(), vehicle.getDepotLon()));
        return toResponse(vehicle, true);
    }

    /**
     * Replaces a vehicle's plate, model and depot.
     *
     * @param id id of the vehicle to change
     * @param request new values; the plate is normalised before the uniqueness check
     * @return the updated vehicle with its availability
     * @throws NotFoundException when no vehicle has that id (HTTP 404)
     * @throws ConflictException when another vehicle already uses the plate, by pre-check or unique constraint
     *     (HTTP 409)
     */
    @Transactional
    public VehicleResponse update(UUID id, VehicleRequest request) {
        Vehicle vehicle = require(id);
        String plate = Vehicle.normalizePlate(request.plate());
        if (vehicleRepository.existsByPlateAndIdNot(plate, id)) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists.");
        }
        vehicle.update(plate, request.model(), request.depotLat(), request.depotLon());
        try {
            vehicleRepository.saveAndFlush(vehicle);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists.");
        }
        return toResponse(vehicle, !availability.busyVehicleIds().contains(id));
    }

    /**
     * Deletes a vehicle that is not on a ride and announces the deletion.
     *
     * @param id id of the vehicle to delete
     * @throws NotFoundException when no vehicle has that id (HTTP 404)
     * @throws ConflictException when the vehicle is on a ride in progress (HTTP 409)
     */
    @Transactional
    public void delete(UUID id) {
        Vehicle vehicle = require(id);
        if (availability.busyVehicleIds().contains(id)) {
            throw new ConflictException("The vehicle is on a ride and cannot be deleted.");
        }
        vehicleRepository.delete(vehicle);
        vehicleRepository.flush();
        // Delivered to RabbitMQ by VehicleEvents only after this transaction commits.
        eventPublisher.publishEvent(new VehicleDeletedEvent(vehicle.getId()));
    }

    /**
     * Loads a vehicle or fails; shared by the other services that need the entity.
     *
     * @param id id of the vehicle
     * @return the managed vehicle entity
     * @throws NotFoundException when no vehicle has that id (HTTP 404)
     */
    public Vehicle require(UUID id) {
        return vehicleRepository.findById(id).orElseThrow(() -> new NotFoundException("Vehicle not found."));
    }

    /**
     * Maps a vehicle to its API representation.
     *
     * @param vehicle the entity to convert
     * @param free whether the vehicle is not on a ride in progress
     * @return the response record
     */
    private static VehicleResponse toResponse(Vehicle vehicle, boolean free) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getPlate(),
                vehicle.getModel(),
                vehicle.getDepotLat(),
                vehicle.getDepotLon(),
                free);
    }
}
