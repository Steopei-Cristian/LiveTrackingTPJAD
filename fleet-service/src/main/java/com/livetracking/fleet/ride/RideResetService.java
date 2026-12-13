package com.livetracking.fleet.ride;

import com.livetracking.contracts.common.RideStatus;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** After a simulator restart no ride is being driven any more, so every ride in progress goes back to planned. */
@Service
public class RideResetService {

    private static final Logger log = LoggerFactory.getLogger(RideResetService.class);

    private final RideRepository rideRepository;

    public RideResetService(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Transactional
    public int resetInProgressRides() {
        List<Ride> inProgress = rideRepository.findByStatus(RideStatus.IN_PROGRESS);
        inProgress.forEach(Ride::resetToPlanned);
        rideRepository.saveAll(inProgress);
        log.info("Simulator restarted: reset {} ride(s) in progress to planned", inProgress.size());
        return inProgress.size();
    }
}
