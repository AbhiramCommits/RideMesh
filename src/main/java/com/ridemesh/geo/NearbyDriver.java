package com.ridemesh.geo;

import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;

public record NearbyDriver(
    UUID id,
    double lat,
    double lon,
    double distanceMeters,
    String status,
    String vehicleClass,
    BigDecimal rating,
    Instant lastSeen
) {}
