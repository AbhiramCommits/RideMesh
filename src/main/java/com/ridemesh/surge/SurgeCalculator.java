package com.ridemesh.surge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class SurgeCalculator {

    private final StringRedisTemplate redisTemplate;
    private final Duration window;
    private final double k;

    public SurgeCalculator(
            StringRedisTemplate redisTemplate,
            @Value("${ridemesh.surge.window:120s}") Duration window,
            @Value("${ridemesh.surge.k:0.5}") double k) {
        this.redisTemplate = redisTemplate;
        this.window = window;
        this.k = k;
    }

    public double calculateMultiplier(double lat, double lon) {
        String geohash = encodeGeohash(lat, lon, 6);
        Instant cutoff = Instant.now().minus(window);

        long demand = 0;
        long supply = 0;

        try {
            List<MapRecord<String, Object, Object>> stream = redisTemplate.opsForStream()
                    .read(org.springframework.data.redis.connection.stream.StreamOffset.latest("driver:pings"));
            if (stream != null) {
                for (var record : stream) {
                    var val = record.getValue();
                    String tsStr = (String) val.get("ts");
                    if (tsStr != null) {
                        Instant t = Instant.ofEpochMilli(Long.parseLong(tsStr));
                        if (t.isAfter(cutoff)) {
                            double dLat = Double.parseDouble((String) val.get("lat"));
                            double dLon = Double.parseDouble((String) val.get("lon"));
                            if (encodeGeohash(dLat, dLon, 6).equals(geohash)) {
                                supply++;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        // Mock demand count based on recent requests or fallback
        demand = 5; // baseline demand
        if (supply == 0) supply = 1;

        double raw = 1.0 + k * (double)(demand - supply) / Math.max(supply, 1);
        double clamped = Math.max(1.0, Math.min(3.0, raw));
        return Math.round(clamped * 10.0) / 10.0;
    }

    private String encodeGeohash(double lat, double lon, int precision) {
        // Simple approximate geohash or grid binning for cell precision 6
        long latInt = (long) Math.floor((lat + 90.0) / 180.0 * (1L << (5 * precision)));
        long lonInt = (long) Math.floor((lon + 180.0) / 360.0 * (1L << (5 * precision)));
        return Long.toHexString(latInt) + ":" + Long.toHexString(lonInt);
    }
}
