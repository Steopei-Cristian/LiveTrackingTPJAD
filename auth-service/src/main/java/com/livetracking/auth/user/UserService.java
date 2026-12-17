package com.livetracking.auth.user;

import com.livetracking.contracts.common.Role;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and deletes login accounts. Called by {@link InternalUserController}, which fleet-service uses when a
 * dispatcher creates or removes a driver. Needs the PostgreSQL {@code users} table.
 */
@Service
public class UserService {

    /** Stores and looks up accounts. */
    private final UserRepository userRepository;
    /** Hashes passwords before they are stored. */
    private final PasswordEncoder passwordEncoder;

    /**
     * Creates the service with its collaborators; Spring calls it.
     *
     * @param userRepository  stores and looks up accounts
     * @param passwordEncoder hashes passwords before storing
     */
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates an account with a fresh random id and a hashed password. The e-mail is trimmed and lower-cased first, so
     * e-mails are unique regardless of case.
     *
     * @param email       the login name; must not be null
     * @param rawPassword the clear-text password, stored only as a BCrypt hash; must not be null
     * @param role        the role to grant; must not be null
     * @return the id of the new account
     * @throws EmailTakenException if an account with that e-mail exists, including when a concurrent request wins the
     *                             race and the database unique constraint rejects the insert
     */
    @Transactional
    public UUID create(String email, String rawPassword, Role role) {
        String normalizedEmail = UserAccount.normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailTakenException();
        }
        UserAccount account =
                new UserAccount(UUID.randomUUID(), normalizedEmail, passwordEncoder.encode(rawPassword), role);
        try {
            userRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailTakenException();
        }
        return account.getId();
    }

    /**
     * Deletes an account. Nothing happens when the id is unknown, so the call is idempotent.
     *
     * @param id the id of the account to delete
     */
    @Transactional
    public void delete(UUID id) {
        userRepository.findById(id).ifPresent(userRepository::delete);
    }
}
