CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE drivers (
    id UUID PRIMARY KEY,
    status TEXT NOT NULL,
    vehicle_class TEXT NOT NULL,
    rating NUMERIC(3,2) NOT NULL,
    last_seen TIMESTAMPTZ NOT NULL,
    location GEOGRAPHY(Point, 4326) NOT NULL
);

CREATE INDEX idx_drivers_location ON drivers USING GIST (location);

CREATE TABLE ride_requests (
    id UUID PRIMARY KEY,
    rider_id UUID NOT NULL,
    pickup GEOGRAPHY(Point, 4326) NOT NULL,
    dropoff GEOGRAPHY(Point, 4326) NOT NULL,
    vehicle_class TEXT NOT NULL,
    state TEXT NOT NULL,
    assigned_driver_id UUID,
    requested_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE trip_events (
    id BIGSERIAL PRIMARY KEY,
    trip_id UUID NOT NULL,
    from_state TEXT,
    to_state TEXT NOT NULL,
    idempotency_key TEXT UNIQUE,
    created_at TIMESTAMPTZ NOT NULL
);
