package com.resolveit.user;

import com.resolveit.user.dto.UserResponse;
import com.resolveit.user.dto.UserSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.EnumSet;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;

    public UserController(CurrentUserService currentUserService, UserRepository userRepository) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    @Operation(summary = "The logged-in user's profile and role")
    public UserResponse me() {
        return UserResponse.from(currentUserService.require());
    }

    /** People a ticket can be assigned to. Staff only. */
    @GetMapping("/assignable")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "Active agents and admins (for the assign dropdown)")
    public List<UserSummary> assignable() {
        return userRepository.findByRoleInAndActiveTrueOrderByFullNameAsc(EnumSet.of(Role.AGENT, Role.ADMIN))
                .stream()
                .map(UserSummary::of)
                .toList();
    }
}
