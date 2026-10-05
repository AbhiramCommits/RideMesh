package com.ridemesh.ws;

import com.ridemesh.domain.Driver;
import com.ridemesh.domain.DriverRepository;
import com.ridemesh.geo.GeoIndex;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Controller
public class DriverLocationController {

    private final GeoIndex geoIndex;
    private final DriverRepository driverRepository;
    private final StringRedisTemplate redisTemplate;

    public DriverLocationController(GeoIndex geoIndex, DriverRepository driverRepository, StringRedisTemplate redisTemplate) {
        this.geoIndex = geoIndex;
        this.driverRepository = driverRepository;
        this.redisTemplate = redisTemplate;
    }

    @MessageMapping("/driver/ping")
    public void handleDriverPing(@Payload DriverPingMessage message) {
        UUID driverId = UUID.fromString(message.driverId());
        Instant ts = message.ts() != null ? Instant.ofEpochMilli(message.ts()) : Instant.now();

        Driver driver = driverRepository.findById(driverId).orElseGet(() -> {
            Driver d = new Driver();
            d.setId(driverId);
            d.setStatus("AVAILABLE");
            d.setVehicleClass(message.vehicleClass() != null ? message.vehicleClass() : "STANDARD");
            d.setRating(new java.math.BigDecimal("5.0"));
            return d;
        });

        driver.setLastSeen(ts);
        org.locationtech.jts.geom.GeometryFactory gf = new org.locationtech.jts.geom.GeometryFactory(new org.locationtech.jts.geom.PrecisionModel(), 4326);
        org.locationtech.jts.geom.Point pt = gf.createPoint(new org.locationtech.jts.geom.Coordinate(message.lon(), message.lat()));
        driver.setLocation(pt);
        driverRepository.save(driver);

        geoIndex.upsertDriver(driverId, message.lat(), message.lon(), ts, driver.getStatus(), driver.getVehicleClass(), driver.getRating().doubleValue());

        // Append to Redis Stream driver:pings
        try {
            redisTemplate.opsForStream().add("driver:pings", Map.of(
                "driverId", message.driverId(),
                "lat", String.valueOf(message.lat()),
                "lon", String.valueOf(message.lon()),
                "ts", String.valueOf(ts.toEpochMilli())
            ));
        } catch (Exception ignored) {}
    }
}

record DriverPingMessage(String driverId, double lat, double lon, Long ts, String vehicleClass) {}
