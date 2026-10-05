package com.ridemesh.surge;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class SurgeController {

    private final SurgeCalculator surgeCalculator;

    public SurgeController(SurgeCalculator surgeCalculator) {
        this.surgeCalculator = surgeCalculator;
    }

    @GetMapping("/api/surge")
    public Map<String, Object> getSurge(@RequestParam double lat, @RequestParam double lon) {
        double multiplier = surgeCalculator.calculateMultiplier(lat, lon);
        return Map.of("lat", lat, "lon", lon, "multiplier", multiplier);
    }
}
