package com.ridemesh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "ridemesh.surge")
public record SurgeProperties(
    Duration window,
    double k
) {}
