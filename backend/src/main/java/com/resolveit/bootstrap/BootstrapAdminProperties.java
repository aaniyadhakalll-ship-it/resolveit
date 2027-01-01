package com.resolveit.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** First admin account, from ADMIN_EMAIL / ADMIN_PASSWORD / ADMIN_FULL_NAME. */
@ConfigurationProperties(prefix = "resolveit.bootstrap-admin")
public record BootstrapAdminProperties(String email, String password, String fullName) {

    public boolean isConfigured() {
        return email != null && !email.isBlank() && password != null && !password.isBlank();
    }
}
