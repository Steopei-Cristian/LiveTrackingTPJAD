package com.livetracking.auth.user;

import com.livetracking.contracts.common.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * A login account, stored in the PostgreSQL table {@code users}. Holds the credentials (e-mail and BCrypt hash) and the
 * role; never the clear-text password. Written by {@link UserService} and {@link DevUserSeeder}, read by
 * {@link com.livetracking.auth.login.AuthService}.
 */
@Entity
@Table(name = "users")
public class UserAccount {

    /** Primary key; also the JWT subject of the user. */
    @Id
    private UUID id;

    /** Login name: trimmed and lower-case, unique. */
    @Column(nullable = false, unique = true, length = 320)
    private String email;

    /** BCrypt hash of the password. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** The role granted to the account, stored by name. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** When the object was created in this service. */
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Required by JPA to load rows; not for application code. */
    protected UserAccount() {}

    /**
     * Creates a new account. The e-mail is normalised by {@link #normalizeEmail(String)} and the creation time is set
     * to now.
     *
     * @param id           the account id; must not be null
     * @param email        the login name; must not be null
     * @param passwordHash the already hashed password; must not be null
     * @param role         the role granted; must not be null
     * @throws NullPointerException if any argument is null
     */
    public UserAccount(UUID id, String email, String passwordHash, Role role) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.email = normalizeEmail(Objects.requireNonNull(email, "email must not be null"));
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.createdAt = Instant.now();
    }

    /**
     * Brings an e-mail to the form used for storage and lookup: trimmed and lower-cased.
     *
     * @param email the e-mail as typed; must not be null
     * @return the normalised e-mail
     * @throws NullPointerException if {@code email} is null
     */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns the account id.
     *
     * @return the id
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the login name.
     *
     * @return the normalised e-mail
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the stored password hash.
     *
     * @return the BCrypt hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns the account's role.
     *
     * @return the role
     */
    public Role getRole() {
        return role;
    }

    /**
     * Returns when the account object was created.
     *
     * @return the creation time
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
