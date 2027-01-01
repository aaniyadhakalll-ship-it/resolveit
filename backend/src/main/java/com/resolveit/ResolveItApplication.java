package com.resolveit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * The starting point of the backend.
 *
 * <p>{@code @SpringBootApplication} tells Spring to scan this package (and every package under it)
 * for classes marked {@code @Component}, {@code @Service}, {@code @RestController}, etc., create one
 * object of each, and wire them together. That automatic wiring is "dependency injection".
 *
 * <p>{@code @ConfigurationPropertiesScan} finds the records that hold our settings
 * (e.g. {@code JwtProperties}) and fills them from application.yml.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ResolveItApplication {

    public static void main(String[] args) {
        SpringApplication.run(ResolveItApplication.class, args);
    }
}
