package com.ridemesh.surge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EtaEstimator {

    private final double detourFactor;
    private final double averageSpeedMps;

    public EtaEstimator(
            @Value("${ridemesh.eta.detour-factor:1.3}") double detourFactor,
            @Value("${ridemesh.eta.average-speed-mps:8.33}") double averageSpeedMps) {
        this.detourFactor = detourFactor;
        this.averageSpeedMps = averageSpeedMps;
    }

    public double estimatePickupSeconds(double distanceMeters) {
        double roadDistance = distanceMeters * detourFactor;
        return roadDistance / averageSpeedMps;
    }
}
