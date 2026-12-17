package com.livetracking.auth.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for {@link UserAccount} (table {@code users}). Needs PostgreSQL; Spring generates the
 * implementation at startup.
 */
public interface UserRepository extends JpaRepository<UserAccount, UUID> {

    /**
     * Finds an account by its e-mail.
     *
     * @param email the e-mail, already normalised (trimmed, lower-case)
     * @return the account, or empty when none matches
     */
    Optional<UserAccount> findByEmail(String email);

    /**
     * Tells whether an account with this e-mail exists.
     *
     * @param email the e-mail, already normalised (trimmed, lower-case)
     * @return true if an account exists
     */
    boolean existsByEmail(String email);
}
