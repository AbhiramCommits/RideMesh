package com.ridemesh.geo;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Component
public class RedisGeoIndex implements GeoIndex {

    private static final Logger log = LoggerFactory.getLogger(RedisGeoIndex.class);
    private static final String GEO_KEY = "ridemesh:drivers:geo";

    private final StringRedisTemplate redisTemplate;
    private final Duration staleAfter;
    private final Counter fallbackCounter;

    public RedisGeoIndex(
            StringRedisTemplate redisTemplate,
            @Value("${ridemesh.driver.stale-after:30s}") Duration staleAfter,
            MeterRegistry meterRegistry) {
        this.redisTemplate = redisTemplate;
        this.staleAfter = staleAfter;
        this.fallbackCounter = Counter.builder("ridemesh.geo.fallback.count")
                .description("Number of fallbacks from Redis to PostGIS geo index")
                .register(meterRegistry);
    }

    @Override
    public void upsertDriver(UUID id, double lat, double lon, Instant ts, String status, String vehicleClass, double rating) {
        try {
            redisTemplate.opsForGeo().add(GEO_KEY, new RedisGeoCommands.GeoLocation<>(
                    id.toString(), new org.springframework.data.geo.Point(lon, lat)));

            String hashKey = "driver:" + id;
            Map<String, String> hashData = new HashMap<>();
            hashData.put("lat", String.valueOf(lat));
            hashData.put("lon", String.valueOf(lon));
            hashData.put("status", status);
            hashData.put("vehicle_class", vehicleClass);
            hashData.put("rating", String.valueOf(rating));
            hashData.put("last_seen", String.valueOf(ts.toEpochMilli()));
            redisTemplate.opsForHash().putAll(hashKey, hashData);
        } catch (Exception e) {
            log.error("Failed to upsert driver in Redis geo index", e);
        }
    }

    @Override
    public List<NearbyDriver> nearest(double lat, double lon, double radiusMeters, int limit, String vehicleClass) {
        try {
            Circle circle = new Circle(new org.springframework.data.geo.Point(lon, lat), new Distance(radiusMeters / 1000.0, Metrics.KILOMETERS));
            RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                    .includeCoordinates()
                    .includeDistance()
                    .sortAscending()
                    .limit(limit * 2);

            var results = redisTemplate.opsForGeo().radius(GEO_KEY, circle, args);
            if (results == null) {
                return Collections.emptyList();
            }

            List<NearbyDriver> drivers = new ArrayList<>();
            Instant now = Instant.now();

            for (var result : results) {
                String driverIdStr = result.getContent().getName();
                String hashKey = "driver:" + driverIdStr;
                Map<Object, Object> hashData = redisTemplate.opsForHash().entries(hashKey);
                if (hashData.isEmpty()) {
                    continue;
                }

                String status = (String) hashData.get("status");
                String vClass = (String) hashData.get("vehicle_class");
                if (!"AVAILABLE".equalsIgnoreCase(status)) {
                    continue;
                }
                if (vehicleClass != null && !vehicleClass.equalsIgnoreCase(vClass)) {
                    continue;
                }

                String lastSeenStr = (String) hashData.get("last_seen");
                if (lastSeenStr != null) {
                    Instant lastSeen = Instant.ofEpochMilli(Long.parseLong(lastSeenStr));
                    if (Duration.between(lastSeen, now).compareTo(staleAfter) > 0) {
                        continue;
                    }
                }

                double dMeters = result.getDistance().getValue() * 1000.0;
                double dLat = result.getContent().getPoint().getY();
                double dLon = result.getContent().getPoint().getX();
                BigDecimal rating = new BigDecimal((String) hashData.getOrDefault("rating", "5.0"));
                Instant lastSeen = lastSeenStr != null ? Instant.ofEpochMilli(Long.parseLong(lastSeenStr)) : now;

                drivers.add(new NearbyDriver(UUID.fromString(driverIdStr), dLat, dLon, dMeters, status, vClass, rating, lastSeen));
                if (drivers.size() >= limit) {
                    break;
                }
            }
            return drivers;
        } catch (Exception e) {
            log.warn("Redis geo index lookup failed, triggering fallback", e);
            fallbackCounter.increment();
            throw new RuntimeException("Redis geo lookup failed", e);
        }
    }

    @Override
    public void remove(UUID id) {
        try {
            redisTemplate.opsForGeo().remove(GEO_KEY, id.toString());
            redisTemplate.delete("driver:" + id);
        } catch (Exception e) {
            log.error("Failed to remove driver from Redis geo index", e);
        }
    }
}
