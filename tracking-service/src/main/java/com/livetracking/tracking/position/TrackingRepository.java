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

/**
 * SQL access to {@code tracking_db} (PostgreSQL with PostGIS): the tables {@code vehicle_positions} (one latest
 * row per vehicle), {@code ride_points} (the full track of each ride) and {@code tracked_rides}. Locations are
 * stored as {@code geography(Point, 4326)}, so distances are in metres on the spheroid. Plain JDBC is used because
 * the spatial functions have no JPA mapping.
 */
@Repository
public class TrackingRepository {
    /** JDBC template; its plain {@code JdbcTemplate} is used for positional-parameter statements. */
    private final NamedParameterJdbcTemplate jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc JDBC template bound to {@code tracking_db}; not {@code null}
     */
    public TrackingRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserts or updates the latest position of a vehicle. An older fix never overwrites a newer one.
     *
     * @param vehicleId  vehicle the fix belongs to; not {@code null}
     * @param lat        latitude in degrees, -90..90
     * @param lon        longitude in degrees, -180..180
     * @param heading    compass bearing in degrees, 0..360
     * @param speedKmh   speed in km/h, not negative
     * @param rideId     ride in progress, or {@code null} if the vehicle is idle
     * @param driverId   user id of the driver on that ride, or {@code null}
     * @param recordedAt instant at which the simulator produced the fix; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the statement fails
     */
    public void upsertPosition(UUID vehicleId, double lat, double lon, double heading, double speedKmh,
            UUID rideId, UUID driverId, java.time.Instant recordedAt) {
        // ST_MakePoint takes (x = lon, y = lat); the cast to geography makes later distances metric.
        // The WHERE guard on the conflict branch drops out-of-order fixes (RabbitMQ redelivery, retries): the stored
        // row is only replaced when the incoming fix is at least as recent.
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

    /**
     * Appends one point to the recorded track of a ride.
     *
     * @param rideId     ride the point belongs to; not {@code null}
     * @param vehicleId  vehicle that produced the point; not {@code null}
     * @param lat        latitude in degrees, -90..90
     * @param lon        longitude in degrees, -180..180
     * @param heading    compass bearing in degrees, 0..360
     * @param speedKmh   speed in km/h, not negative
     * @param recordedAt instant at which the simulator produced the fix; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the statement fails
     */
    public void appendRidePoint(UUID rideId, UUID vehicleId, double lat, double lon, double heading,
            double speedKmh, java.time.Instant recordedAt) {
        // Append-only: every fix is kept, ordered later by (recorded_at, id) when the track is read.
        jdbc.getJdbcTemplate().update("""
                INSERT INTO ride_points (ride_id, vehicle_id, location, heading, speed_kmh, recorded_at)
                VALUES (?, ?, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?, ?, ?)
                """, rideId, vehicleId, lon, lat, heading, speedKmh, java.sql.Timestamp.from(recordedAt));
    }

    /**
     * Creates the tracking record of a ride; if it already exists nothing changes.
     *
     * @param rideId    identifier of the ride; not {@code null}
     * @param vehicleId vehicle assigned to the ride; not {@code null}
     * @param driverId  user id of the driver; not {@code null}
     * @param startedAt start instant; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the statement fails
     */
    public void startRide(UUID rideId, UUID vehicleId, UUID driverId, java.time.Instant startedAt) {
        // DO NOTHING makes the ride-started event idempotent when RabbitMQ redelivers it.
        jdbc.getJdbcTemplate().update("""
                INSERT INTO tracked_rides (ride_id, vehicle_id, driver_id, started_at)
                VALUES (?, ?, ?, ?) ON CONFLICT (ride_id) DO NOTHING
                """, rideId, vehicleId, driverId, java.sql.Timestamp.from(startedAt));
    }

    /**
     * Stamps the completion time on a ride that is still open.
     *
     * @param rideId      identifier of the ride; not {@code null}
     * @param completedAt completion instant; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the statement fails
     */
    public void completeRide(UUID rideId, java.time.Instant completedAt) {
        // The IS NULL guard keeps the first completion time if the event is delivered twice.
        jdbc.getJdbcTemplate().update("""
                UPDATE tracked_rides SET completed_at = ?
                WHERE ride_id = ? AND completed_at IS NULL
                """, java.sql.Timestamp.from(completedAt), rideId);
    }

    /**
     * Deletes every ride that never completed, with its points.
     *
     * @return the number of {@code tracked_rides} rows removed
     * @throws org.springframework.dao.DataAccessException if a statement fails
     */
    public int resetIncompleteRides() {
        // Points are deleted first because they are selected through the open rides; after the second statement
        // the open rides would no longer be found.
        jdbc.getJdbcTemplate().update("""
                DELETE FROM ride_points WHERE ride_id IN
                    (SELECT ride_id FROM tracked_rides WHERE completed_at IS NULL)
                """);
        return jdbc.getJdbcTemplate().update("DELETE FROM tracked_rides WHERE completed_at IS NULL");
    }

    /**
     * Removes the latest-position row of a vehicle.
     *
     * @param vehicleId identifier of the vehicle; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the statement fails
     */
    public void deleteVehicle(UUID vehicleId) {
        jdbc.getJdbcTemplate().update("DELETE FROM vehicle_positions WHERE vehicle_id = ?", vehicleId);
    }

    /**
     * Looks a tracked ride up.
     *
     * @param rideId identifier of the ride; not {@code null}
     * @return the ride, or empty if no ride-started event was ever recorded for it
     * @throws org.springframework.dao.DataAccessException if the query fails
     */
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

    /**
     * Reads the recorded points of a ride.
     *
     * @param rideId identifier of the ride; not {@code null}
     * @return the points oldest first; empty if none were recorded
     * @throws org.springframework.dao.DataAccessException if the query fails
     */
    public List<TrackPoint> findRidePoints(UUID rideId) {
        // location is geography; casting to geometry exposes ST_Y/ST_X as plain lat/lon. The id column breaks ties
        // between points with the same timestamp so the order is stable.
        return jdbc.getJdbcTemplate().query("""
                SELECT ST_Y(location::geometry) AS lat, ST_X(location::geometry) AS lon, recorded_at
                FROM ride_points WHERE ride_id = ? ORDER BY recorded_at, id
                """, (rs, row) -> new TrackPoint(rs.getDouble("lat"), rs.getDouble("lon"),
                rs.getTimestamp("recorded_at").toInstant()), rideId);
    }

    /**
     * Measures the distance from a point to each candidate vehicle's last known position.
     *
     * @param lat        latitude of the reference point in degrees, -90..90
     * @param lon        longitude of the reference point in degrees, -180..180
     * @param vehicleIds candidate vehicle ids; not {@code null}; duplicates are collapsed
     * @return the candidates nearest first, ties broken by vehicle id; a vehicle with no stored position has a
     *         {@code null} distance and comes last; empty if {@code vehicleIds} is empty
     * @throws org.springframework.dao.DataAccessException if the query fails
     */
    public List<NearestVehicleResponse> nearest(double lat, double lon, List<UUID> vehicleIds) {
        if (vehicleIds.isEmpty()) return List.of();
        var params = new MapSqlParameterSource()
                .addValue("vehicleIds", vehicleIds)
                .addValue("lon", lon)
                .addValue("lat", lat);
        // Start from the requested ids (not from vehicle_positions) and LEFT JOIN, so a vehicle that never reported
        // a position still appears, with a NULL distance. ST_Distance on geography returns metres.
        // NULLS LAST pushes those unknown-position vehicles to the end; vehicle_id makes equal distances stable.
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

    /**
     * Computes the length of each ride's recorded polyline.
     *
     * @param rideIds ride ids to measure; not {@code null}
     * @return one entry per ride that has at least two points, with the length in metres; empty if
     *         {@code rideIds} is empty
     * @throws org.springframework.dao.DataAccessException if the query fails
     */
    public List<DrivenDistanceResponse> drivenDistances(List<UUID> rideIds) {
        if (rideIds.isEmpty()) return List.of();
        return jdbc.getJdbcTemplate().query(con -> {
            // ST_MakeLine(... ORDER BY recorded_at, id) is an aggregate: it joins the points of one ride, in the order
            // they were driven, into a single line. ST_Length on the geography cast gives metres along that line.
            // A line needs two points, hence HAVING count(*) >= 2. The uuid[] is bound as a JDBC array for ANY(?).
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
