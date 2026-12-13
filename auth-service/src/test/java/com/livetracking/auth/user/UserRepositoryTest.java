package com.livetracking.auth.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.livetracking.contracts.common.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private UserRepository repository;

    @Test
    void storesEmailLowerCasedAndFindsIt() {
        repository.save(new UserAccount(UUID.randomUUID(), " Dana@Example.COM ", "hash", Role.DRIVER));

        assertThat(repository.findByEmail("dana@example.com")).isPresent();
        assertThat(repository.existsByEmail("dana@example.com")).isTrue();
    }

    @Test
    void rejectsASecondUserWithTheSameEmail() {
        repository.saveAndFlush(new UserAccount(UUID.randomUUID(), "a@b.test", "h", Role.DRIVER));

        assertThatThrownBy(() ->
                        repository.saveAndFlush(new UserAccount(UUID.randomUUID(), "a@b.test", "h", Role.DRIVER)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
