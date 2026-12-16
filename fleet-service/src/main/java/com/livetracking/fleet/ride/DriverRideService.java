package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.ForbiddenException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.notification.NotificationService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DriverRideService {

    private static final Logger log = LoggerFactory.getLogger(DriverRideService.class);

    private final DriverRepository driverRepository;
    private final RideRepository rideRepository;
    private final Availability availability;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public DriverRideService(
            DriverRepository driverRepository,
            RideRepository rideRepository,
            Availability availability,
            NotificationService notificationService,
            ApplicationEventPublisher eventPublisher,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this.driverRepository = driverRepository;
        this.rideRepository = rideRepository;
        this.availability = availability;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RideResponse current(UUID userId) {
        Driver driver = requireDriver(userId);
        Ride ride = rideRepository
                .findFirstByDriverIdAndStatusOrderByCreatedAtAsc(driver.getId(), RideStatus.IN_PROGRESS)
                .or(() -> rideRepository.findFirstByDriverIdAndStatusOrderByCreatedAtAsc(
                        driver.getId(), RideStatus.PLANNED))
                .orElseThrow(() -> new NotFoundException("No ride assigned."));
        return RideMapper.toResponse(ride);
    }

    @Transactional(readOnly = true)
    public List<RideResponse> history(UUID userId) {
        Driver driver = requireDriver(userId);
        return rideRepository
                .findByDriverIdAndStatusOrderByCompletedAtDesc(driver.getId(), RideStatus.COMPLETED)
                .stream()
                .map(RideMapper::toResponse)
                .toList();
    }

    public RideResponse start(UUID rideId, UUID userId) {
        try {
            return transactionTemplate.execute(status -> doStart(rideId, userId));
        } catch (ObjectOptimisticLockingFailureException | DataIntegrityViolationException ex) {
            throw new ConflictException("The ride could not be started. Try again.");
        }
    }

    private RideResponse doStart(UUID rideId, UUID userId) {
        Ride ride = rideRepository.findById(rideId).orElseThrow(() -> new NotFoundException("Ride not found."));
        Driver driver = requireDriver(userId);
        if (!ride.isPlanned()) {
            throw new ConflictException("The ride has already started.");
        }
        if (ride.getVehicleId() == null || ride.getDriverId() == null) {
            throw new ConflictException("The ride needs a truck and a driver before it can start.");
        }
        if (!ride.getDriverId().equals(driver.getId())) {
            throw new ForbiddenException("This ride is assigned to another driver.");
        }
        if (availability.busyVehicleIds().contains(ride.getVehicleId())) {
            throw new ConflictException("The truck is already on a ride.");
        }
        if (availability.busyDriverIds().contains(ride.getDriverId())) {
            throw new ConflictException("The driver is already on a ride.");
        }

        ride.start(clock.instant());
        rideRepository.saveAndFlush(ride);
        notificationService.rideStarted(ride);
        eventPublisher.publishEvent(new RideStartedEvent(
                ride.getId(),
                ride.getVehicleId(),
                driver.getUserId(),
                ride.getRoute(),
                ride.getDistanceM(),
                ride.getDurationS()));
        return RideMapper.toResponse(ride);
    }

    @Transactional
    public void complete(UUID rideId) {
        Ride ride = rideRepository.findById(rideId).orElse(null);
        if (ride == null) {
            log.warn("Ignoring ride.completed for unknown ride {}", rideId);
            return;
        }
        if (ride.getStatus() != RideStatus.IN_PROGRESS) {
            log.info("Ignoring ride.completed for ride {} in status {}", rideId, ride.getStatus());
            return;
        }
        ride.complete(clock.instant());
        rideRepository.save(ride);
        notificationService.rideCompleted(ride);
    }

    private Driver requireDriver(UUID userId) {
        return driverRepository
                .findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("This account is not a driver."));
    }
}
