package com.livetracking.auth.user;

import com.livetracking.contracts.common.Role;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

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

    @Transactional
    public void delete(UUID id) {
        userRepository.findById(id).ifPresent(userRepository::delete);
    }
}
