package com.ridemesh.matching;

import com.ridemesh.domain.Driver;
import com.ridemesh.domain.DriverRepository;
import com.ridemesh.domain.RideRequest;
import com.ridemesh.geo.GeoIndex;
import com.ridemesh.geo.NearbyDriver;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class MatchingService {

    private final GeoIndex geoIndex;
    private final DriverRepository driverRepository;
    private final StringRedisTemplate redisTemplate;

    private static final String CLAIM_LUA = """
        local statusKey = 'driver:' .. KEYS[1] .. ':status'
        local currentStatus = redis.call('hget', 'driver:' .. KEYS[1], 'status')
        if currentStatus == 'AVAILABLE' then
            redis.call('hset', 'driver:' .. KEYS[1], 'status', 'BUSY')
            return 1
        else
            return 0
        end
    """;

    public MatchingService(GeoIndex geoIndex, DriverRepository driverRepository, StringRedisTemplate redisTemplate) {
        this.geoIndex = geoIndex;
        this.driverRepository = driverRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public UUID match(RideRequest request) {
        double lat = request.getPickup().getY();
        double lon = request.getPickup().getX();
        String vehicleClass = request.getVehicleClass();

        double[] radii = {500.0, 1500.0, 4000.0};
        for (double radius : radii) {
            List<NearbyDriver> candidates = geoIndex.nearest(lat, lon, radius, 10, vehicleClass);
            if (candidates.isEmpty()) {
                continue;
            }

            // Score candidates by estimated pickup seconds (distance / 8.33 mps) and rating (higher rating preferred, score = distance - rating * 100)
            candidates.sort((d1, d2) -> {
                double score1 = d1.distanceMeters() - (d1.rating().doubleValue() * 50.0);
                double score2 = d2.distanceMeters() - (d2.rating().doubleValue() * 50.0);
                return Double.compare(score1, score2);
            });

            for (NearbyDriver candidate : candidates) {
                if (tryClaimDriver(candidate.id())) {
                    // Update driver in DB
                    Driver driver = driverRepository.findById(candidate.id()).orElse(null);
                    if (driver != null) {
                        driver.setStatus("BUSY");
                        driverRepository.save(driver);
                    }
                    // Also update Redis hash
                    redisTemplate.opsForHash().put("driver:" + candidate.id(), "status", "BUSY");
                    return candidate.id();
                }
            }
        }
        return null;
    }

    private boolean tryClaimDriver(UUID driverId) {
        try {
            DefaultRedisScript<Long> script = new DefaultRedisScript<>(CLAIM_LUA, Long.class);
            Long result = redisTemplate.execute(script, Collections.singletonList(driverId.toString()));
            return result != null && result == 1L;
        } catch (Exception e) {
            // Fallback to SET NX PX
            String lockKey = "driver:" + driverId + ":claim";
            Boolean success = redisTemplate.opsForValue().setIfAbsent(lockKey, "CLAIMED", Duration.ofSeconds(10));
            return Boolean.TRUE.equals(success);
        }
    }
}
