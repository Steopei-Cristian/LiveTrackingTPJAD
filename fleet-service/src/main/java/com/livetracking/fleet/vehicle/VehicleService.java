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

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final Availability availability;
    private final ApplicationEventPublisher eventPublisher;

    public VehicleService(
            VehicleRepository vehicleRepository,
            Availability availability,
            ApplicationEventPublisher eventPublisher) {
        this.vehicleRepository = vehicleRepository;
        this.availability = availability;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> list() {
        Set<UUID> busy = availability.busyVehicleIds();
        return vehicleRepository.findAll().stream()
                .sorted(Comparator.comparing(Vehicle::getPlate))
                .map(v -> toResponse(v, !busy.contains(v.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(UUID id) {
        Vehicle vehicle = require(id);
        return toResponse(vehicle, !availability.busyVehicleIds().contains(id));
    }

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
        eventPublisher.publishEvent(
                new VehicleCreatedEvent(vehicle.getId(), vehicle.getDepotLat(), vehicle.getDepotLon()));
        return toResponse(vehicle, true);
    }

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

    @Transactional
    public void delete(UUID id) {
        Vehicle vehicle = require(id);
        if (availability.busyVehicleIds().contains(id)) {
            throw new ConflictException("The vehicle is on a ride and cannot be deleted.");
        }
        vehicleRepository.delete(vehicle);
        vehicleRepository.flush();
        eventPublisher.publishEvent(new VehicleDeletedEvent(vehicle.getId()));
    }

    public Vehicle require(UUID id) {
        return vehicleRepository.findById(id).orElseThrow(() -> new NotFoundException("Vehicle not found."));
    }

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
