package com.livetracking.tracking.position;

import com.livetracking.contracts.api.tracking.TrackPoint;
import com.livetracking.contracts.internal.DrivenDistanceResponse;
import com.livetracking.contracts.internal.NearestVehicleResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TrackingRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public TrackingRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void upsertPosition(UUID vehicleId, double lat, double lon, double heading, double speedKmh,
            UUID rideId, UUID driverId, java.time.Instant recordedAt) {
        jdbc.getJdbcTemplate().update("""
                INSERT INTO vehicle_positions (vehicle_id, location, heading, speed_kmh, ride_id, driver_id, recorded_at)
                VALUES (?, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?, ?, ?, ?, ?)
                ON CONFLICT (vehicle_id) DO UPDATE SET
                    location = EXCLUDED.location,
                    heading = EXCLUDED.heading,
                    speed_kmh = EXCLUDED.speed_kmh,
                    ride_id = EXCLUDED.ride_id,
                    driver_id = EXCLUDED.driver_id,
                    recorded_at = EXCLUDED.recorded_at
                WHERE vehicle_positions.recorded_at <= EXCLUDED.recorded_at
                """, vehicleId, lon, lat, heading, speedKmh, rideId, driverId, java.sql.Timestamp.from(recordedAt));
    }

    public void appendRidePoint(UUID rideId, UUID vehicleId, double lat, double lon, double heading,
            double speedKmh, java.time.Instant recordedAt) {
        jdbc.getJdbcTemplate().update("""
                INSERT INTO ride_points (ride_id, vehicle_id, location, heading, speed_kmh, recorded_at)
                VALUES (?, ?, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?, ?, ?)
                """, rideId, vehicleId, lon, lat, heading, speedKmh, java.sql.Timestamp.from(recordedAt));
    }

    public void startRide(UUID rideId, UUID vehicleId, UUID driverId, java.time.Instant startedAt) {
        jdbc.getJdbcTemplate().update("""
                INSERT INTO tracked_rides (ride_id, vehicle_id, driver_id, started_at)
                VALUES (?, ?, ?, ?) ON CONFLICT (ride_id) DO NOTHING
                """, rideId, vehicleId, driverId, java.sql.Timestamp.from(startedAt));
    }

    public void completeRide(UUID rideId, java.time.Instant completedAt) {
        jdbc.getJdbcTemplate().update("""
                UPDATE tracked_rides SET completed_at = ?
                WHERE ride_id = ? AND completed_at IS NULL
                """, java.sql.Timestamp.from(completedAt), rideId);
    }

    public int resetIncompleteRides() {
        jdbc.getJdbcTemplate().update("""
                DELETE FROM ride_points WHERE ride_id IN
                    (SELECT ride_id FROM tracked_rides WHERE completed_at IS NULL)
                """);
        return jdbc.getJdbcTemplate().update("DELETE FROM tracked_rides WHERE completed_at IS NULL");
    }

    public void deleteVehicle(UUID vehicleId) {
        jdbc.getJdbcTemplate().update("DELETE FROM vehicle_positions WHERE vehicle_id = ?", vehicleId);
    }

    public Optional<TrackedRide> findRide(UUID rideId) {
        return jdbc.getJdbcTemplate().query("""
                SELECT ride_id, vehicle_id, driver_id, started_at, completed_at
                FROM tracked_rides WHERE ride_id = ?
                """, (rs, row) -> new TrackedRide(rs.getObject("ride_id", UUID.class),
                rs.getObject("vehicle_id", UUID.class), rs.getObject("driver_id", UUID.class),
                rs.getTimestamp("started_at").toInstant(),
                rs.getTimestamp("completed_at") == null ? null : rs.getTimestamp("completed_at").toInstant()), rideId)
                .stream().findFirst();
    }

    public List<TrackPoint> findRidePoints(UUID rideId) {
        return jdbc.getJdbcTemplate().query("""
                SELECT ST_Y(location::geometry) AS lat, ST_X(location::geometry) AS lon, recorded_at
                FROM ride_points WHERE ride_id = ? ORDER BY recorded_at, id
                """, (rs, row) -> new TrackPoint(rs.getDouble("lat"), rs.getDouble("lon"),
                rs.getTimestamp("recorded_at").toInstant()), rideId);
    }

    public List<NearestVehicleResponse> nearest(double lat, double lon, List<UUID> vehicleIds) {
        if (vehicleIds.isEmpty()) return List.of();
        var params = new MapSqlParameterSource()
                .addValue("vehicleIds", vehicleIds)
                .addValue("lon", lon)
                .addValue("lat", lat);
        return jdbc.query("""
                WITH requested(vehicle_id) AS (
                    SELECT DISTINCT unnest(ARRAY[:vehicleIds]::uuid[])
                )
                SELECT r.vehicle_id,
                       CASE WHEN p.vehicle_id IS NULL THEN NULL
                            ELSE ST_Distance(p.location, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography)
                       END AS distance_m
                FROM requested r
                LEFT JOIN vehicle_positions p ON p.vehicle_id = r.vehicle_id
                ORDER BY distance_m NULLS LAST, r.vehicle_id
                """, params, (rs, row) -> new NearestVehicleResponse(
                rs.getObject("vehicle_id", UUID.class),
                rs.getObject("distance_m") == null ? null : rs.getDouble("distance_m")));
    }

    public List<DrivenDistanceResponse> drivenDistances(List<UUID> rideIds) {
        if (rideIds.isEmpty()) return List.of();
        return jdbc.getJdbcTemplate().query(con -> {
            var statement = con.prepareStatement("""
                    SELECT ride_id,
                           ST_Length(ST_MakeLine(location::geometry ORDER BY recorded_at, id)::geography) AS driven_m
                    FROM ride_points
                    WHERE ride_id = ANY(?)
                    GROUP BY ride_id
                    HAVING count(*) >= 2
                    """);
            statement.setArray(1, con.createArrayOf("uuid", rideIds.toArray()));
            return statement;
        }, (rs, row) -> new DrivenDistanceResponse(rs.getObject("ride_id", UUID.class), rs.getDouble("driven_m")));
    }
}
