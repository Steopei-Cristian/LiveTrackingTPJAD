package com.livetracking.auth.login;

import com.livetracking.auth.token.TokenService;
import com.livetracking.auth.user.UserAccount;
import com.livetracking.auth.user.UserRepository;
import com.livetracking.contracts.api.auth.LoginRequest;
import com.livetracking.contracts.api.auth.LoginResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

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
