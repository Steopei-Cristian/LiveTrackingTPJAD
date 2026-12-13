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

@Component
@ConditionalOnProperty(name = "seed.enabled", havingValue = "true", matchIfMissing = true)
public class DevUserSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DevUserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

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

    private record SeedUser(UUID id, String email, String password, Role role) {}
}
