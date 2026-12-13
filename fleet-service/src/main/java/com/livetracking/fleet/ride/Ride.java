package com.livetracking.fleet.ride;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rides")
public class Ride {

    @Id
    private UUID id;

    @Column(name = "origin_lat", nullable = false)
    private double originLat;

    @Column(name = "origin_lon", nullable = false)
    private double originLon;

    @Column(name = "origin_label", nullable = false, length = 300)
    private String originLabel;

    @Column(name = "destination_lat", nullable = false)
    private double destinationLat;

    @Column(name = "destination_lon", nullable = false)
    private double destinationLon;

    @Column(name = "destination_label", nullable = false, length = 300)
    private String destinationLabel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "route", columnDefinition = "jsonb", nullable = false)
    private List<LatLon> route;

    @Column(name = "distance_m", nullable = false)
    private double distanceM;

    @Column(name = "duration_s", nullable = false)
    private double durationS;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RideStatus status;

    @Column(name = "vehicle_id")
    private UUID vehicleId;

    @Column(name = "driver_id")
    private UUID driverId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected Ride() {}

    public Ride(
            UUID id,
            Place origin,
            Place destination,
            List<LatLon> route,
            double distanceM,
            double durationS,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        setOrigin(origin);
        setDestination(destination);
        this.route = List.copyOf(Objects.requireNonNull(route, "route must not be null"));
        this.distanceM = distanceM;
        this.durationS = durationS;
        this.status = RideStatus.PLANNED;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public void updatePlaces(Place origin, Place destination) {
        setOrigin(origin);
        setDestination(destination);
    }

    public void updateRoute(List<LatLon> route, double distanceM, double durationS) {
        this.route = List.copyOf(Objects.requireNonNull(route, "route must not be null"));
        this.distanceM = distanceM;
        this.durationS = durationS;
    }

    public void assign(UUID vehicleId, UUID driverId) {
        this.vehicleId = Objects.requireNonNull(vehicleId, "vehicleId must not be null");
        this.driverId = Objects.requireNonNull(driverId, "driverId must not be null");
    }

    public void start(Instant now) {
        if (this.status != RideStatus.PLANNED) {
            throw new IllegalStateException("Only a planned ride can be started.");
        }
        this.status = RideStatus.IN_PROGRESS;
        this.startedAt = Objects.requireNonNull(now, "now must not be null");
    }

    public void complete(Instant now) {
        if (this.status != RideStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only a ride in progress can be completed.");
        }
        this.status = RideStatus.COMPLETED;
        this.completedAt = Objects.requireNonNull(now, "now must not be null");
    }

    public void resetToPlanned() {
        if (this.status != RideStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only a ride in progress can be reset to planned.");
        }
        this.status = RideStatus.PLANNED;
        this.startedAt = null;
    }

    public boolean isPlanned() {
        return this.status == RideStatus.PLANNED;
    }

    private void setOrigin(Place origin) {
        Objects.requireNonNull(origin, "origin must not be null");
        this.originLat = origin.lat();
        this.originLon = origin.lon();
        this.originLabel = Objects.requireNonNull(origin.label(), "origin label must not be null").trim();
    }

    private void setDestination(Place destination) {
        Objects.requireNonNull(destination, "destination must not be null");
        this.destinationLat = destination.lat();
        this.destinationLon = destination.lon();
        this.destinationLabel =
                Objects.requireNonNull(destination.label(), "destination label must not be null").trim();
    }

    public UUID getId() {
        return id;
    }

    public double getOriginLat() {
        return originLat;
    }

    public double getOriginLon() {
        return originLon;
    }

    public String getOriginLabel() {
        return originLabel;
    }

    public Place getOrigin() {
        return new Place(originLat, originLon, originLabel);
    }

    public double getDestinationLat() {
        return destinationLat;
    }

    public double getDestinationLon() {
        return destinationLon;
    }

    public String getDestinationLabel() {
        return destinationLabel;
    }

    public Place getDestination() {
        return new Place(destinationLat, destinationLon, destinationLabel);
    }

    public List<LatLon> getRoute() {
        return route;
    }

    public double getDistanceM() {
        return distanceM;
    }

    public double getDurationS() {
        return durationS;
    }

    public RideStatus getStatus() {
        return status;
    }

    public UUID getVehicleId() {
        return vehicleId;
    }

    public UUID getDriverId() {
        return driverId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public long getVersion() {
        return version;
    }
}
