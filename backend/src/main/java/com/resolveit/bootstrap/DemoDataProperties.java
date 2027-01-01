package com.resolveit.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** DEMO_DATA_ENABLED=true fills an empty database with realistic sample tickets. */
@ConfigurationProperties(prefix = "resolveit.demo-data")
public record DemoDataProperties(boolean enabled, String password) {
}
