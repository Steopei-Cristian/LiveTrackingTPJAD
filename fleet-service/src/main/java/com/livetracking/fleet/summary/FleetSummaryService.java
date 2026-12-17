package com.livetracking.fleet.summary;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.RideRepository;
import com.livetracking.fleet.vehicle.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds the fleet-wide counters shown on the dispatcher dashboard, from {@code fleet_db}.
 *
 * <p>Used by {@link FleetSummaryController}, which only the {@code DISPATCHER} role may call.
 */
@Service
public class FleetSummaryService {

    /** Source of the vehicle total. */
    private final VehicleRepository vehicleRepository;

    /** Source of the driver total. */
    private final DriverRepository driverRepository;

    /** Source of the per-status ride counts. */
    private final RideRepository rideRepository;

    /** Tells which vehicles and drivers are busy. */
    private final Availability availability;

    /**
     * Creates the service.
     *
     * @param vehicleRepository vehicle persistence; must not be null
     * @param driverRepository driver persistence; must not be null
     * @param rideRepository ride persistence; must not be null
     * @param availability busy vehicle and driver lookup; must not be null
     */
    public FleetSummaryService(
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            RideRepository rideRepository,
            Availability availability) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.rideRepository = rideRepository;
        this.availability = availability;
    }

    /**
     * Computes the counters.
     *
     * @return total and free vehicles, total and free drivers, and the number of planned, in-progress and
     *     completed rides; "free" means not on a ride in progress
     */
    @Transactional(readOnly = true)
    public FleetSummaryResponse summary() {
        long vehiclesTotal = vehicleRepository.count();
        long vehiclesBusy = vehicleRepository.findAllById(availability.busyVehicleIds()).size();
        long driversTotal = driverRepository.count();
        long driversBusy = driverRepository.findAllById(availability.busyDriverIds()).size();
        return new FleetSummaryResponse(
                vehiclesTotal,
                vehiclesTotal - vehiclesBusy,
                driversTotal,
                driversTotal - driversBusy,
                rideRepository.countByStatus(RideStatus.PLANNED),
                rideRepository.countByStatus(RideStatus.IN_PROGRESS),
                rideRepository.countByStatus(RideStatus.COMPLETED));
    }
}
