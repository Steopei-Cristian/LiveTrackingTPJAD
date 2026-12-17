package com.livetracking.auth.login;

import com.livetracking.auth.token.TokenService;
import com.livetracking.auth.user.UserAccount;
import com.livetracking.auth.user.UserRepository;
import com.livetracking.contracts.api.auth.LoginRequest;
import com.livetracking.contracts.api.auth.LoginResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Checks a login attempt against the stored BCrypt hash and issues a token. Called by {@link AuthController}. Needs
 * PostgreSQL (the {@code users} table).
 */
@Service
public class AuthService {

    /** Looks up accounts by e-mail. */
    private final UserRepository userRepository;
    /** Compares the typed password with the stored hash. */
    private final PasswordEncoder passwordEncoder;
    /** Issues the JWT after a successful check. */
    private final TokenService tokenService;

    /**
     * Creates the service with its collaborators; Spring calls it.
     *
     * @param userRepository  looks up accounts by e-mail
     * @param passwordEncoder compares the typed password with the stored hash
     * @param tokenService    issues the JWT after a successful check
     */
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /**
     * Authenticates a user. The e-mail is matched case-insensitively and without surrounding spaces.
     *
     * @param request the e-mail and clear-text password; neither may be null
     * @return a response with the token, the user id and the role
     * @throws InvalidCredentialsException if no account has that e-mail, or the password does not match its hash
     */
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = UserAccount.normalizeEmail(request.email());
        UserAccount user = userRepository.findByEmail(normalizedEmail).orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        String token = tokenService.issue(user.getId(), user.getRole());
        return new LoginResponse(token, user.getId(), user.getRole());
    }
}
