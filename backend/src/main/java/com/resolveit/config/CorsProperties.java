package com.resolveit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Which websites may call this API from a browser (CORS). Set CORS_ALLOWED_ORIGINS to a
 * comma-separated list, e.g. "http://localhost:5173,https://resolveit.vercel.app".
 */
@ConfigurationProperties(prefix = "resolveit.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
