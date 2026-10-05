package com.ridemesh.geo;

import jakarta.persistence.EntityManager;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class PostgisGeoIndex {

    private final EntityManager entityManager;

    public PostgisGeoIndex(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @SuppressWarnings("unchecked")
    public List<NearbyDriver> nearest(double lat, double lon, double radiusMeters, int limit, String vehicleClass) {
        String sql = """
            SELECT id, status, vehicle_class, rating, last_seen, 
                   ST_Y(location::geometry) as lat, ST_X(location::geometry) as lon,
                   ST_Distance(location, ST_MakePoint(:lon, :lat)::geography) as distance
            FROM drivers
            WHERE status = 'AVAILABLE'
              AND (:vehicleClass IS NULL OR vehicle_class = :vehicleClass)
              AND ST_DWithin(location, ST_MakePoint(:lon, :lat)::geography, :radius)
            ORDER BY distance ASC
            LIMIT :limit
        """;

        var query = entityManager.createNativeQuery(sql)
                .setParameter("lon", lon)
                .setParameter("lat", lat)
                .setParameter("radius", radiusMeters)
                .setParameter("limit", limit)
                .setParameter("vehicleClass", vehicleClass);

        List<Object[]> rows = query.getResultList();
        List<NearbyDriver> drivers = new ArrayList<>();
        for (Object[] row : rows) {
            UUID id = (UUID) row[0];
            String status = (String) row[1];
            String vClass = (String) row[2];
            BigDecimal rating = (BigDecimal) row[3];
            Instant lastSeen = ((Timestamp) row[4]).toInstant();
            double dLat = ((Number) row[5]).doubleValue();
            double dLon = ((Number) row[6]).doubleValue();
            double distance = ((Number) row[7]).doubleValue();

            drivers.add(new NearbyDriver(id, dLat, dLon, distance, status, vClass, rating, lastSeen));
        }
        return drivers;
    }
}
