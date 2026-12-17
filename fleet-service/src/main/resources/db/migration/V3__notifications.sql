CREATE TABLE notifications (
    id         UUID         PRIMARY KEY,
    type       VARCHAR(30)  NOT NULL,
    ride_id    UUID         NOT NULL,
    vehicle_id UUID,
    title      VARCHAR(100) NOT NULL,
    body       VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    read_at    TIMESTAMPTZ
);

CREATE INDEX notifications_created_at_idx ON notifications (created_at DESC);
