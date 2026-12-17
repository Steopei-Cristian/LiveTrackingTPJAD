package com.livetracking.fleet.ride;

import com.livetracking.contracts.common.RideStatus;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * After a simulator restart no ride is being driven any more, so every ride in progress goes back to planned.
 *
 * <p>Triggered by {@link SimulatorStartedListener} when the gps-simulator announces {@code simulator.started} on
 * {@code trucks.events}; updates {@code fleet_db}.
 */
@Service
public class RideResetService {

    /** Logger for the reset summary. */
    private static final Logger log = LoggerFactory.getLogger(RideResetService.class);

    /** Persistence of rides. */
    private final RideRepository rideRepository;

    /**
     * Creates the service.
     *
     * @param rideRepository ride persistence; must not be null
     */
    public RideResetService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    /**
     * Moves every {@code IN_PROGRESS} ride back to {@code PLANNED}, keeping its truck and driver.
     *
     * @return how many rides were reset; 0 when none was in progress
     */
    @Transactional
    public int resetInProgressRides() {
        List<Ride> inProgress = rideRepository.findByStatus(RideStatus.IN_PROGRESS);
        inProgress.forEach(Ride::resetToPlanned);
        rideRepository.saveAll(inProgress);
        log.info("Simulator restarted: reset {} ride(s) in progress to planned", inProgress.size());
        return inProgress.size();
    }
}
