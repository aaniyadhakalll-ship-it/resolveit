package com.resolveit.user;

import com.resolveit.common.dto.PageResponse;
import com.resolveit.common.exception.BadRequestException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.common.exception.NotFoundException;
import com.resolveit.user.dto.UpdateUserRequest;
import com.resolveit.user.dto.UserResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** User management for admins (FR-4). */
@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Role role, String search, int page, int size, User actor) {
        requireAdmin(actor);
        List<Specification<User>> filters = new ArrayList<>();
        if (role != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("role"), role));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            filters.add((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(root.get("email"), pattern)));
        }
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("fullName"));
        return PageResponse.from(userRepository.findAll(Specification.allOf(filters), pageable), UserResponse::from);
    }

    @Transactional
    public UserResponse update(Long userId, UpdateUserRequest request, User actor) {
        requireAdmin(actor);
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        boolean removingOwnAdmin = target.sameAs(actor)
                && ((request.role() != null && request.role() != Role.ADMIN)
                || Boolean.FALSE.equals(request.active()));
        if (removingOwnAdmin) {
            // Stops an admin accidentally locking everyone out of user management.
            throw new BadRequestException("You can't remove your own admin access or deactivate yourself");
        }

        if (request.role() != null) {
            target.changeRole(request.role());
        }
        if (request.active() != null) {
            target.setActive(request.active());
        }
        return UserResponse.from(target); // changes are saved automatically when the transaction ends
    }

    /**
     * The URL rule already requires ROLE_ADMIN in the token. This second check uses the role stored
     * in the database right now, in case the user was demoted after their token was issued.
     */
    static void requireAdmin(User actor) {
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Administrator access required");
        }
    }
}
