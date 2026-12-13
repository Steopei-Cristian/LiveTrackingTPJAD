package com.livetracking.auth.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.auth.TestJwtConfig;
import com.livetracking.contracts.common.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@Testcontainers
@Import(TestJwtConfig.class)
class DevUserSeederTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private UserRepository repository;

    @Autowired
    private DevUserSeeder seeder;

    @Test
    void seedsFourUsersWithTheirFixedIds() {
        assertThat(repository.count()).isEqualTo(4);
        assertThat(repository.findById(UUID.fromString("00000000-0000-0000-0000-000000000001")))
                .get()
                .extracting(UserAccount::getRole)
                .isEqualTo(Role.DISPATCHER);
    }

    @Test
    void doesNothingWhenUsersExist() throws Exception {
        seeder.run(new DefaultApplicationArguments());

        assertThat(repository.count()).isEqualTo(4);
    }
}
