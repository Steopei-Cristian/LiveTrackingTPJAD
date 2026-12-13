CREATE TABLE vehicles (
    id        UUID             PRIMARY KEY,
    plate     VARCHAR(20)      NOT NULL UNIQUE,
    model     VARCHAR(100)     NOT NULL,
    depot_lat DOUBLE PRECISION NOT NULL,
    depot_lon DOUBLE PRECISION NOT NULL
);

CREATE TABLE drivers (
    id         UUID         PRIMARY KEY,
    user_id    UUID         NOT NULL UNIQUE,
    name       VARCHAR(200) NOT NULL,
    phone      VARCHAR(50)  NOT NULL,
    licence_no VARCHAR(50)  NOT NULL
);
