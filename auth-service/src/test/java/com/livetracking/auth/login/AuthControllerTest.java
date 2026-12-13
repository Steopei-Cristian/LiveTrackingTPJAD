package com.livetracking.auth.login;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.auth.config.GlobalExceptionHandler;
import com.livetracking.auth.config.SecurityConfig;
import com.livetracking.auth.token.TokenService;
import com.livetracking.auth.user.UserAccount;
import com.livetracking.auth.user.UserRepository;
import com.livetracking.contracts.common.Role;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, AuthService.class})
class AuthControllerTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TokenService tokenService;

    private UserAccount dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new UserAccount(
                USER_ID, "dispatcher@livetracking.test", passwordEncoder.encode("secret123"), Role.DISPATCHER);
    }

    @Test
    void returnsTokenUserIdAndRole() throws Exception {
        when(userRepository.findByEmail("dispatcher@livetracking.test")).thenReturn(Optional.of(dispatcher));
        when(tokenService.issue(USER_ID, Role.DISPATCHER)).thenReturn("signed");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"dispatcher@livetracking.test","password":"secret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("signed"))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.role").value("DISPATCHER"));
    }

    @Test
    void acceptsEmailInAnyCaseWithSpaces() throws Exception {
        when(userRepository.findByEmail("dispatcher@livetracking.test")).thenReturn(Optional.of(dispatcher));
        when(tokenService.issue(USER_ID, Role.DISPATCHER)).thenReturn("signed");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":" Dispatcher@LiveTracking.test ","password":"secret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("signed"))
                .andExpect(jsonPath("$.role").value("DISPATCHER"));
    }

    @Test
    void rejectsAWrongPassword() throws Exception {
        when(userRepository.findByEmail("dispatcher@livetracking.test")).thenReturn(Optional.of(dispatcher));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"dispatcher@livetracking.test","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void rejectsAnUnknownEmailWithTheSameMessage() throws Exception {
        when(userRepository.findByEmail("nobody@livetracking.test")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@livetracking.test","password":"secret123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void rejectsABlankPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"dispatcher@livetracking.test","password":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
