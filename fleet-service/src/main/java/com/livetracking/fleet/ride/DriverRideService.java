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

/**
 * Driver-side business rules for rides: reading one's own rides, starting a ride, and recording its completion.
 *
 * <p>Starting a ride raises a {@code RideStartedEvent} that {@link RideEvents} publishes to {@code trucks.events}
 * after commit, which makes the gps-simulator drive the truck. Completion arrives the other way, as a
 * {@code ride.completed} message handled by {@link RideCompletedListener}. Callers of the driver endpoints must
 * hold the {@code DRIVER} role; the user is identified by auth-service user id and mapped to a {@link Driver}.
 */
@Service
public class DriverRideService {

    /** Logger for ignored or unexpected completion messages. */
    private static final Logger log = LoggerFactory.getLogger(DriverRideService.class);

    /** Maps the JWT user id to a driver profile. */
    private final DriverRepository driverRepository;

    /** Persistence of rides. */
    private final RideRepository rideRepository;

    /** Tells whether the truck or driver is already on another ride. */
    private final Availability availability;

    /** Stores and pushes the dispatcher notifications for started and completed rides. */
    private final NotificationService notificationService;

    /** Publishes the in-process ride-started event that {@link RideEvents} forwards after commit. */
    private final ApplicationEventPublisher eventPublisher;

    /** Lets {@link #start(UUID, UUID)} run in a transaction it controls, so commit-time failures can be caught. */
    private final TransactionTemplate transactionTemplate;

    /** Time source for the start and completion timestamps. */
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param driverRepository driver persistence; must not be null
     * @param rideRepository ride persistence; must not be null
     * @param availability busy truck and driver lookup; must not be null
     * @param notificationService notification creation; must not be null
     * @param eventPublisher Spring event publisher; must not be null
     * @param transactionTemplate programmatic transaction support; must not be null
     * @param clock time source; must not be null
     */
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

    /**
     * Returns the ride the driver should be working on: the one in progress, otherwise the oldest planned one.
     *
     * @param userId auth-service user id of the logged-in driver (the JWT subject)
     * @return the active ride
     * @throws ForbiddenException when the user has no driver profile (HTTP 403)
     * @throws NotFoundException when no ride in progress or planned is assigned to the driver (HTTP 404)
     */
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

    /**
     * Lists the driver's completed rides.
     *
     * @param userId auth-service user id of the logged-in driver (the JWT subject)
     * @return completed rides, most recently completed first; empty when there are none
     * @throws ForbiddenException when the user has no driver profile (HTTP 403)
     */
    @Transactional(readOnly = true)
    public List<RideResponse> history(UUID userId) {
        Driver driver = requireDriver(userId);
        return rideRepository
                .findByDriverIdAndStatusOrderByCompletedAtDesc(driver.getId(), RideStatus.COMPLETED)
                .stream()
                .map(RideMapper::toResponse)
                .toList();
    }

    /**
     * Starts a planned ride on behalf of its assigned driver, in one transaction.
     *
     * @param rideId id of the ride to start
     * @param userId auth-service user id of the logged-in driver (the JWT subject)
     * @return the ride, now {@code IN_PROGRESS}
     * @throws NotFoundException when no ride has that id (HTTP 404)
     * @throws ForbiddenException when the user has no driver profile or the ride is assigned to another driver
     *     (HTTP 403)
     * @throws ConflictException when the ride is not planned, has no truck or driver, its truck or driver is
     *     already on another ride, or a concurrent update to the ride is detected (optimistic lock or constraint
     *     violation) (HTTP 409)
     */
    public RideResponse start(UUID rideId, UUID userId) {
        try {
            return transactionTemplate.execute(status -> doStart(rideId, userId));
        } catch (ObjectOptimisticLockingFailureException | DataIntegrityViolationException ex) {
            throw new ConflictException("The ride could not be started. Try again.");
        }
    }

    /**
     * Validates and performs the start inside the transaction opened by {@link #start(UUID, UUID)}.
     *
     * @param rideId id of the ride to start
     * @param userId auth-service user id of the logged-in driver
     * @return the ride, now {@code IN_PROGRESS}
     * @throws NotFoundException when no ride has that id
     * @throws ForbiddenException when the user is not a driver or the ride belongs to another driver
     * @throws ConflictException when the ride is not startable or its truck or driver is busy
     */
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
        // Flush so a version or constraint conflict surfaces before the notification is stored and the event raised.
        rideRepository.saveAndFlush(ride);
        notificationService.rideStarted(ride);
        // Delivered to RabbitMQ by RideEvents only after this transaction commits.
        eventPublisher.publishEvent(new RideStartedEvent(
                ride.getId(),
                ride.getVehicleId(),
                driver.getUserId(),
                ride.getRoute(),
                ride.getDistanceM(),
                ride.getDurationS()));
        return RideMapper.toResponse(ride);
    }

    /**
     * Marks a ride completed when the simulator reports it. Idempotent: an unknown ride or one not in progress is
     * logged and ignored, so redelivered messages do no harm and never throw.
     *
     * @param rideId id of the ride reported as completed
     */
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

    /**
     * Loads the driver profile of a logged-in user.
     *
     * @param userId auth-service user id (the JWT subject)
     * @return the matching driver
     * @throws ForbiddenException when the user has no driver profile (HTTP 403)
     */
    private Driver requireDriver(UUID userId) {
        return driverRepository
                .findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("This account is not a driver."));
    }
}
