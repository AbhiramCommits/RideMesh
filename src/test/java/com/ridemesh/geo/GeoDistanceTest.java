package com.ridemesh.geo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeoDistanceTest {

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371000; // Radius of earth in meters
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    @Test
    void testHaversineAccuracy() {
        // New York Times Square to Empire State Building
        double lat1 = 40.7580, lon1 = -73.9855;
        double lat2 = 40.7484, lon2 = -73.9857;
        double dist = haversine(lat1, lon1, lat2, lon2);
        assertTrue(dist > 1000 && dist < 1200, "Distance should be approx 1070 meters");
    }
}
