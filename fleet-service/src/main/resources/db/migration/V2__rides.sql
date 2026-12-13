CREATE TABLE rides (
    id                UUID             PRIMARY KEY,
    origin_lat        DOUBLE PRECISION NOT NULL,
    origin_lon        DOUBLE PRECISION NOT NULL,
    origin_label      VARCHAR(300)     NOT NULL,
    destination_lat   DOUBLE PRECISION NOT NULL,
    destination_lon   DOUBLE PRECISION NOT NULL,
    destination_label VARCHAR(300)     NOT NULL,
    route             JSONB            NOT NULL,
    distance_m        DOUBLE PRECISION NOT NULL,
    duration_s        DOUBLE PRECISION NOT NULL,
    status            VARCHAR(20)      NOT NULL,
    vehicle_id        UUID             REFERENCES vehicles (id) ON DELETE SET NULL,
    driver_id         UUID             REFERENCES drivers (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ      NOT NULL,
    started_at        TIMESTAMPTZ,
    completed_at      TIMESTAMPTZ,
    version           BIGINT           NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uq_rides_in_progress_vehicle
    ON rides (vehicle_id)
    WHERE status = 'IN_PROGRESS';

CREATE UNIQUE INDEX uq_rides_in_progress_driver
    ON rides (driver_id)
    WHERE status = 'IN_PROGRESS';
