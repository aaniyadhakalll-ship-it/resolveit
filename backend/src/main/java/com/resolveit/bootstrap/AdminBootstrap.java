package com.resolveit.bootstrap;

import com.resolveit.user.Role;
import com.resolveit.user.User;
import com.resolveit.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Creates the very first admin account at startup, from environment variables.
 *
 * <p>Why not let people register as admin? Because then anyone could. Self-registration always
 * makes an EMPLOYEE (FR-3); this bootstrap admin can then promote other users.
 * It does nothing if ADMIN_EMAIL/ADMIN_PASSWORD aren't set or the account already exists.
 */
@Component
@Order(1)
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final BootstrapAdminProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AdminBootstrap(BootstrapAdminProperties properties, UserRepository userRepository,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured()) {
            if (userRepository.countByRoleAndActiveTrue(Role.ADMIN) == 0) {
                log.warn("No admin account exists and ADMIN_EMAIL/ADMIN_PASSWORD are not set. "
                        + "Set them to create the first administrator.");
            }
            return;
        }
        String email = User.normalizeEmail(properties.email());
        if (userRepository.existsByEmail(email)) {
            return;
        }
        if (properties.password().length() < 12) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters");
        }
        String name = properties.fullName() == null || properties.fullName().isBlank()
                ? "System Administrator" : properties.fullName();
        userRepository.save(new User(email, name, passwordEncoder.encode(properties.password()), Role.ADMIN,
                Instant.now(clock)));
        log.info("Created bootstrap administrator account {}", email);
    }
}
