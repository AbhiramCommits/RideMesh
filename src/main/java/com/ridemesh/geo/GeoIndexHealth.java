package com.ridemesh.geo;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Primary
@Component
public class GeoIndexHealth implements GeoIndex {

    private static final Logger log = LoggerFactory.getLogger(GeoIndexHealth.class);

    private final RedisGeoIndex redisGeoIndex;
    private final PostgisGeoIndex postgisGeoIndex;

    public GeoIndexHealth(RedisGeoIndex redisGeoIndex, PostgisGeoIndex postgisGeoIndex) {
        this.redisGeoIndex = redisGeoIndex;
        this.postgisGeoIndex = postgisGeoIndex;
    }

    @Override
    public void upsertDriver(UUID id, double lat, double lon, Instant ts, String status, String vehicleClass, double rating) {
        redisGeoIndex.upsertDriver(id, lat, lon, ts, status, vehicleClass, rating);
    }

    @Override
    public List<NearbyDriver> nearest(double lat, double lon, double radiusMeters, int limit, String vehicleClass) {
        try {
            List<NearbyDriver> drivers = redisGeoIndex.nearest(lat, lon, radiusMeters, limit, vehicleClass);
            if (drivers.size() < limit) {
                List<NearbyDriver> pgDrivers = postgisGeoIndex.nearest(lat, lon, radiusMeters, limit, vehicleClass);
                var map = new java.util.LinkedHashMap<UUID, NearbyDriver>();
                for (var d : drivers) map.put(d.id(), d);
                for (var d : pgDrivers) map.putIfAbsent(d.id(), d);
                return new java.util.ArrayList<>(map.values()).stream().limit(limit).toList();
            }
            return drivers;
        } catch (Exception e) {
            log.warn("Redis geo index failure caught in GeoIndexHealth, falling back entirely to PostGIS", e);
            return postgisGeoIndex.nearest(lat, lon, radiusMeters, limit, vehicleClass);
        }
    }

    @Override
    public void remove(UUID id) {
        redisGeoIndex.remove(id);
    }
}
