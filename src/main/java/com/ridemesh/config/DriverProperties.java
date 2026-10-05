package com.ridemesh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "ridemesh.driver")
public record DriverProperties(
    Duration staleAfter
) {}
