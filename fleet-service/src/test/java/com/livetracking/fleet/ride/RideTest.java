package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RideTest {

    private static Ride plannedRide() {
        return new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Destination"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                Instant.parse("2026-12-13T10:00:00Z"));
    }

    @Test
    void startSetsInProgressAndStartedAt() {
        Ride ride = plannedRide();
        Instant startTime = Instant.parse("2026-12-13T10:15:00Z");

        ride.start(startTime);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.IN_PROGRESS);
        assertThat(ride.getStartedAt()).isEqualTo(startTime);
        assertThat(ride.isPlanned()).isFalse();
    }

    @Test
    void completeSetsCompletedAndCompletedAt() {
        Ride ride = plannedRide();
        ride.start(Instant.parse("2026-12-13T10:15:00Z"));
        Instant finishTime = Instant.parse("2026-12-13T10:30:00Z");

        ride.complete(finishTime);

        assertThat(ride.getStatus()).isEqualTo(RideStatus.COMPLETED);
        assertThat(ride.getCompletedAt()).isEqualTo(finishTime);
    }

    @Test
    void cannotStartTwice() {
        Ride ride = plannedRide();
        ride.start(Instant.parse("2026-12-13T10:15:00Z"));

        assertThatThrownBy(() -> ride.start(Instant.parse("2026-12-13T10:20:00Z")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotCompleteAPlannedRide() {
        Ride ride = plannedRide();

        assertThatThrownBy(() -> ride.complete(Instant.parse("2026-12-13T10:30:00Z")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resetClearsStartedAt() {
        Ride ride = plannedRide();
        ride.start(Instant.parse("2026-12-13T10:15:00Z"));

        ride.resetToPlanned();

        assertThat(ride.getStatus()).isEqualTo(RideStatus.PLANNED);
        assertThat(ride.getStartedAt()).isNull();
        assertThat(ride.isPlanned()).isTrue();
    }
}
