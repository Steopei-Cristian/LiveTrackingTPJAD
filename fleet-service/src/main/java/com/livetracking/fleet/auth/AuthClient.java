package com.livetracking.fleet.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.common.ErrorResponse;
import com.livetracking.contracts.common.Role;
import com.livetracking.contracts.internal.CreateUserRequest;
import com.livetracking.contracts.internal.CreateUserResponse;
import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.UpstreamException;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AuthClient {

    private static final String AUTH_UNREACHABLE = "The auth service could not be reached.";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AuthClient(
            RestClient.Builder builder,
            @Value("${services.auth-url}") String authUrl,
            ObjectMapper objectMapper) {
        this.restClient = builder.baseUrl(authUrl).build();
        this.objectMapper = objectMapper;
    }

    public UUID createDriverLogin(String email, String password) {
        try {
            CreateUserResponse response = restClient
                    .post()
                    .uri(InternalPaths.USERS)
                    .body(new CreateUserRequest(email, password, Role.DRIVER))
                    .retrieve()
                    .onStatus(status -> status.value() == 409, (req, res) -> {
                        throw new ConflictException(readConflictMessage(res.getBody()));
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new UpstreamException(AUTH_UNREACHABLE);
                    })
                    .body(CreateUserResponse.class);
            if (response == null || response.userId() == null) {
                throw new UpstreamException(AUTH_UNREACHABLE);
            }
            return response.userId();
        } catch (RestClientException ex) {
            throw new UpstreamException(AUTH_UNREACHABLE, ex);
        }
    }

    public void deleteLogin(UUID userId) {
        try {
            restClient
                    .delete()
                    .uri(InternalPaths.USERS + "/{id}", userId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new UpstreamException(AUTH_UNREACHABLE);
                    })
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new UpstreamException(AUTH_UNREACHABLE, ex);
        }
    }

    private String readConflictMessage(InputStream body) {
        try {
            ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
            if (error != null && error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (IOException ignored) {
            // Fall through to default message.
        }
        return "A user with this email already exists.";
    }
}
