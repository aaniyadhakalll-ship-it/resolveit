package com.resolveit.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Database access for users.
 *
 * <p>This is only an <em>interface</em>: we never write a class that implements it. Spring Data
 * reads the method names ("findByEmail" = "WHERE email = ?") and generates the code at startup.
 * {@code JpaRepository<User, Long>} also gives us save, findById, findAll, etc. for free, and
 * {@code JpaSpecificationExecutor} lets the admin screen build flexible searches.
 */
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleInAndActiveTrueOrderByFullNameAsc(Collection<Role> roles);

    long countByRoleAndActiveTrue(Role role);
}
