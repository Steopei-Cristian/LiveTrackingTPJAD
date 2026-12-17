package com.livetracking.auth.user;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.common.Role;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads the demo accounts from the classpath file {@code seed/users.json} when the {@code users} table is empty, so
 * a fresh database is immediately usable. Runs once at startup; disabled with {@code SEED_ENABLED=false}. Needs
 * PostgreSQL. Passwords in the file are clear text and are hashed before saving, so the file is for development only.
 */
@Component
@ConditionalOnProperty(name = "seed.enabled", havingValue = "true", matchIfMissing = true)
public class DevUserSeeder implements ApplicationRunner {

    /** Counts and saves accounts. */
    private final UserRepository userRepository;
    /** Hashes the seed passwords before saving. */
    private final PasswordEncoder passwordEncoder;
    /**
     * Parses {@code seed/users.json}.
     */
    private final ObjectMapper objectMapper;

    /**
     * Creates the seeder with its collaborators; Spring calls it.
     *
     * @param userRepository  counts and saves accounts
     * @param passwordEncoder hashes the seed passwords
     * @param objectMapper    parses the seed file
     */
    public DevUserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    /**
     * Seeds the accounts, unless the table already holds any, in which case nothing is changed.
     *
     * @param args the application arguments, unused
     * @throws IOException if {@code seed/users.json} cannot be read or parsed
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (userRepository.count() > 0) {
            return;
        }
        ClassPathResource resource = new ClassPathResource("seed/users.json");
        List<SeedUser> seedUsers;
        try (InputStream in = resource.getInputStream()) {
            seedUsers = objectMapper.readValue(in, new TypeReference<>() {});
        }
        List<UserAccount> accounts = seedUsers.stream()
                .map(u -> new UserAccount(u.id(), u.email(), passwordEncoder.encode(u.password()), u.role()))
                .toList();
        userRepository.saveAll(accounts);
    }

    /**
     * One entry of {@code seed/users.json}.
     *
     * @param id       fixed account id, so other services' seed data can refer to it
     * @param email    the login name
     * @param password the clear-text password, hashed on load
     * @param role     the role granted
     */
    private record SeedUser(UUID id, String email, String password, Role role) {}
}
