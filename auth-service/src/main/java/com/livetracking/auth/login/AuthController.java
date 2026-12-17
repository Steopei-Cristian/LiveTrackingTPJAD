package com.livetracking.auth.login;

import com.livetracking.contracts.api.auth.LoginRequest;
import com.livetracking.contracts.api.auth.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public login endpoint of auth-service, reached through the gateway at {@code /api/auth/login}. No token is required;
 * every authenticated request in the system begins with this call. Needs PostgreSQL.
 */
@RestController
public class AuthController {

    /** Checks the credentials and issues the token. */
    private final AuthService authService;

    /**
     * Creates the controller; Spring calls it.
     *
     * @param authService checks the credentials and issues the token
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Logs a user in.
     *
     * @param request the e-mail (valid address) and password (not blank); validation failures answer 400
     * @return the signed token, the user id and the role
     * @throws InvalidCredentialsException if the e-mail is unknown or the password is wrong (mapped to 401)
     */
    @PostMapping("/api/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
