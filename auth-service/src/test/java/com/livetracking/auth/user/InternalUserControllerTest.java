package com.livetracking.auth.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.auth.TestJwtConfig;
import com.livetracking.contracts.internal.CreateUserResponse;
import com.livetracking.contracts.internal.InternalPaths;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(TestJwtConfig.class)
class InternalUserControllerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void createsALoginThatCanLogIn() throws Exception {
        String createBody = mockMvc.perform(post(InternalPaths.USERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"newdriver@livetracking.test","password":"driver-pass-1","role":"DRIVER"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        CreateUserResponse created = objectMapper.readValue(createBody, CreateUserResponse.class);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"newdriver@livetracking.test","password":"driver-pass-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(created.userId().toString()))
                .andExpect(jsonPath("$.role").value("DRIVER"));
    }

    @Test
    void rejectsATakenEmailIgnoringCase() throws Exception {
        mockMvc.perform(post(InternalPaths.USERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"a@b.test","password":"pass1","role":"DRIVER"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post(InternalPaths.USERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"A@B.test","password":"pass2","role":"DRIVER"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A user with this email already exists."));
    }

    @Test
    void deletesALogin() throws Exception {
        String createBody = mockMvc.perform(post(InternalPaths.USERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"todelete@livetracking.test","password":"pass1","role":"DRIVER"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID userId = objectMapper.readValue(createBody, CreateUserResponse.class).userId();

        mockMvc.perform(delete(InternalPaths.USERS + "/" + userId)).andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"todelete@livetracking.test","password":"pass1"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deletingAnUnknownIdIsNotAnError() throws Exception {
        mockMvc.perform(delete(InternalPaths.USERS + "/" + UUID.randomUUID())).andExpect(status().isNoContent());
    }
}
