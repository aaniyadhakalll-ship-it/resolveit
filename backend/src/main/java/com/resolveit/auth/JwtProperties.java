package com.resolveit.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Token settings from the {@code resolveit.jwt} section of application.yml.
 *
 * <p>The checks in the constructor run at startup: if JWT_SECRET is missing or too short, the app
 * refuses to start with a clear message, instead of running with a weak or empty key.
 */
@ConfigurationProperties(prefix = "resolveit.jwt")
public record JwtProperties(String secret, long expiryMinutes, String issuer) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set and be at least 32 characters long. "
                            + "Generate one with: openssl rand -base64 48");
        }
        if (expiryMinutes <= 0) {
            expiryMinutes = 60;
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "resolveit";
        }
    }

    /** The key used to sign tokens with HMAC-SHA256. */
    public SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
