package com.resolveit.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * A person who can log in. One object of this class = one row in the {@code users} table.
 *
 * <p>{@code @Entity} tells JPA/Hibernate "this class maps to a table"; each field with
 * {@code @Column} maps to a column. We never expose this class directly in the API, because it
 * contains the password hash. Controllers return DTOs such as {@code UserResponse} instead.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // the database picks the id
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING) // store "AGENT", not a fragile number
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** JPA needs a no-argument constructor to build objects from rows. Not for our own use. */
    protected User() {
    }

    public User(String email, String fullName, String passwordHash, Role role, Instant createdAt) {
        this.email = normalizeEmail(email);
        this.fullName = fullName.trim();
        this.passwordHash = passwordHash;
        this.role = Objects.requireNonNull(role);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /** Emails are compared case-insensitively, so we always store them lower-case. */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isStaff() {
        return role.isStaff();
    }

    /** Compare users by database id (safe even when Hibernate hands us a lazy "proxy" object). */
    public boolean sameAs(User other) {
        return other != null && id != null && id.equals(other.getId());
    }

    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole);
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
