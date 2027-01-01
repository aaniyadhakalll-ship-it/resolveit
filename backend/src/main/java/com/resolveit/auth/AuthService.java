package com.resolveit.auth;

import com.resolveit.auth.dto.AuthResponse;
import com.resolveit.auth.dto.LoginRequest;
import com.resolveit.auth.dto.RegisterRequest;
import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.UnauthorizedException;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import com.resolveit.user.UserRepository;
import com.resolveit.user.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/** Registration and login (FR-1 to FR-3). */
@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    /**
     * A real BCrypt hash of a throwaway value. When someone logs in with an unknown email we
     * still run one password check against this, so the response takes the same time as for a
     * real account. Otherwise an attacker could time responses to discover which emails exist.
     */
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("timing-equaliser-not-a-real-password");
    }

    /** Self-registration always creates an EMPLOYEE (FR-3). Only admins can grant other roles. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = userRepository.save(new User(
                email,
                request.fullName(),
                passwordEncoder.encode(request.password()),
                Role.EMPLOYEE,
                Instant.now(clock)));
        return tokenFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(User.normalizeEmail(request.email()));
        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        User user = found.get();
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        if (!user.isActive()) {
            throw new UnauthorizedException("This account has been deactivated. Contact your IT administrator.");
        }
        return tokenFor(user);
    }

    private AuthResponse tokenFor(User user) {
        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }
}
