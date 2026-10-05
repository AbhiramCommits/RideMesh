package com.ridemesh.geo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface GeoIndex {
    void upsertDriver(UUID id, double lat, double lon, Instant ts, String status, String vehicleClass, double rating);
    List<NearbyDriver> nearest(double lat, double lon, double radiusMeters, int limit, String vehicleClass);
    void remove(UUID id);
}
