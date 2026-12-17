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

/**
 * HTTP client for the internal user endpoints of auth-service ({@code /internal/users}).
 *
 * <p>fleet-service owns drivers but not their credentials: creating or deleting a driver also creates or removes
 * the matching login in auth-service, whose base URL comes from the property {@code services.auth-url}. The
 * endpoints are internal and unauthenticated; the gateway never routes them.
 */
@Component
public class AuthClient {

    /** Message of every {@link UpstreamException} raised when auth-service fails or cannot be reached. */
    private static final String AUTH_UNREACHABLE = "The auth service could not be reached.";

    /** HTTP client bound to the auth-service base URL. */
    private final RestClient restClient;

    /** Jackson mapper used to read the error body of a 409 response. */
    private final ObjectMapper objectMapper;

    /**
     * Builds the client against auth-service.
     *
     * @param builder Spring's {@link RestClient.Builder}; a base URL is applied to it
     * @param authUrl base URL of auth-service, from {@code services.auth-url}; must be non-blank
     * @param objectMapper mapper used to decode auth-service error bodies; must not be null
     */
    public AuthClient(
            RestClient.Builder builder,
            @Value("${services.auth-url}") String authUrl,
            ObjectMapper objectMapper) {
        this.restClient = builder.baseUrl(authUrl).build();
        this.objectMapper = objectMapper;
    }

    /**
     * Creates a login with the {@code DRIVER} role in auth-service.
     *
     * @param email login email of the new driver; must not be already registered in auth-service
     * @param password initial plain-text password; auth-service hashes it
     * @return the id of the created auth user, which becomes the driver's {@code userId}
     * @throws ConflictException when auth-service answers 409 because the email is taken (mapped to HTTP 409 by
     *     {@code GlobalExceptionHandler}); carries auth-service's message
     * @throws UpstreamException when auth-service answers 5xx, is unreachable, or returns no user id (mapped to
     *     HTTP 502)
     */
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

    /**
     * Deletes a login in auth-service; used when a driver is deleted and to undo a half-finished driver creation.
     *
     * @param userId id of the auth user to remove; an unknown id is not an error unless auth-service answers 5xx
     * @throws UpstreamException when auth-service answers 5xx or is unreachable (mapped to HTTP 502)
     */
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

    /**
     * Extracts the human-readable message from a 409 response body.
     *
     * @param body the response body stream; expected to be an {@link ErrorResponse} JSON document
     * @return the message sent by auth-service, or a default "email already exists" text when the body is
     *     missing, malformed or blank
     */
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
