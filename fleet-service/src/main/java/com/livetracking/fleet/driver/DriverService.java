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

@Service
public class DriverService {

    private final DriverRepository driverRepository;
    private final AuthClient authClient;
    private final Availability availability;

    public DriverService(DriverRepository driverRepository, AuthClient authClient, Availability availability) {
        this.driverRepository = driverRepository;
        this.authClient = authClient;
        this.availability = availability;
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> list() {
        Set<UUID> busy = availability.busyDriverIds();
        return driverRepository.findAll().stream()
                .sorted(Comparator.comparing(Driver::getName))
                .map(d -> toResponse(d, !busy.contains(d.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public DriverResponse get(UUID id) {
        Driver driver = require(id);
        return toResponse(driver, !availability.busyDriverIds().contains(id));
    }

    public DriverResponse create(DriverCreateRequest request) {
        UUID userId = authClient.createDriverLogin(request.email(), request.password());
        Driver driver = new Driver(UUID.randomUUID(), userId, request.name(), request.phone(), request.licenceNo());
        try {
            driverRepository.save(driver);
        } catch (RuntimeException ex) {
            authClient.deleteLogin(userId);
            throw ex;
        }
        return toResponse(driver, true);
    }

    @Transactional
    public DriverResponse update(UUID id, DriverUpdateRequest request) {
        Driver driver = require(id);
        driver.update(request.name(), request.phone(), request.licenceNo());
        driverRepository.save(driver);
        return toResponse(driver, !availability.busyDriverIds().contains(id));
    }

    @Transactional
    public void delete(UUID id) {
        Driver driver = require(id);
        if (availability.busyDriverIds().contains(id)) {
            throw new ConflictException("The driver is on a ride and cannot be deleted.");
        }
        driverRepository.delete(driver);
        authClient.deleteLogin(driver.getUserId());
    }

    public Driver require(UUID id) {
        return driverRepository.findById(id).orElseThrow(() -> new NotFoundException("Driver not found."));
    }

    private static DriverResponse toResponse(Driver driver, boolean free) {
        return new DriverResponse(
                driver.getId(), driver.getUserId(), driver.getName(), driver.getPhone(), driver.getLicenceNo(), free);
    }
}
