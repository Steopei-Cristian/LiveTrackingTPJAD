package com.livetracking.fleet.summary;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.RideRepository;
import com.livetracking.fleet.vehicle.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FleetSummaryService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final RideRepository rideRepository;
    private final Availability availability;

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
