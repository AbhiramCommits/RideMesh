package com.ridemesh.matching;

import com.ridemesh.domain.*;
import com.ridemesh.geo.GeoIndex;
import com.ridemesh.geo.NearbyDriver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

class MatchingServiceUnitTest {

    private GeoIndex geoIndex;
    private DriverRepository driverRepository;
    private StringRedisTemplate redisTemplate;
    private HashOperations<String, Object, Object> hashOperations;
    private CandidateScorer candidateScorer;
    private MatchingService matchingService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        geoIndex = Mockito.mock(GeoIndex.class);
        driverRepository = Mockito.mock(DriverRepository.class);
        redisTemplate = Mockito.mock(StringRedisTemplate.class);
        candidateScorer = Mockito.mock(CandidateScorer.class);
        hashOperations = Mockito.mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        matchingService = new MatchingService(geoIndex, driverRepository, redisTemplate, candidateScorer);
    }

    @Test
    void testMatchingSuccess() {
        UUID driverId = UUID.randomUUID();
        RideRequest request = new RideRequest();
        request.setId(UUID.randomUUID());
        org.locationtech.jts.geom.GeometryFactory gf = new org.locationtech.jts.geom.GeometryFactory(new org.locationtech.jts.geom.PrecisionModel(), 4326);
        request.setPickup(gf.createPoint(new org.locationtech.jts.geom.Coordinate(-73.9855, 40.7580)));
        request.setVehicleClass("STANDARD");

        List<NearbyDriver> list = new ArrayList<>();
        list.add(new NearbyDriver(
                driverId, 40.7580, -73.9855, 100.0, "AVAILABLE", "STANDARD", new BigDecimal("4.9"), Instant.now()
        ));

        when(geoIndex.nearest(anyDouble(), anyDouble(), anyDouble(), anyInt(), anyString()))
                .thenReturn(list);

        Driver driver = new Driver();
        driver.setId(driverId);
        driver.setStatus("AVAILABLE");
        when(driverRepository.findById(driverId)).thenReturn(java.util.Optional.of(driver));
        
        when(redisTemplate.execute(any(org.springframework.data.redis.core.script.RedisScript.class), anyList()))
                .thenReturn(1L);

        when(candidateScorer.scoreAndSort(anyList())).thenAnswer(inv -> inv.getArgument(0));

        UUID matched = matchingService.match(request);
        assertEquals(driverId, matched, "Should match the driver successfully");
    }
}
