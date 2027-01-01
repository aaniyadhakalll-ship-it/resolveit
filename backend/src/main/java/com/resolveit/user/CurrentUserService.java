package com.resolveit.user;

import com.resolveit.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Answers "who is making this request?".
 *
 * <p>The security filter has already verified the token and stored it in the
 * {@code SecurityContextHolder}. We take the user id from the token's subject and load the user
 * from the database, so role changes and deactivations apply immediately, even though the
 * token itself stays valid until it expires.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new UnauthorizedException("Not authenticated");
        }
        long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new UnauthorizedException("Invalid token subject");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("This account no longer exists"));
        if (!user.isActive()) {
            throw new UnauthorizedException("This account has been deactivated");
        }
        return user;
    }
}
