package com.ridemesh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ridemesh.eta")
public record EtaProperties(
    double detourFactor,
    double averageSpeedMps
) {}
