package com.livetracking.auth.user;

import com.livetracking.contracts.internal.CreateUserRequest;
import com.livetracking.contracts.internal.CreateUserResponse;
import com.livetracking.contracts.internal.InternalPaths;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service-to-service endpoints on {@link InternalPaths#USERS}. Called by fleet-service over HTTP to create a login for a
 * new driver and to remove it again. There is no authentication here; the gateway never routes {@code /internal/**}.
 */
@RestController
public class InternalUserController {

    /** Performs the account changes. */
    private final UserService userService;

    /**
     * Creates the controller; Spring calls it.
     *
     * @param userService performs the account changes
     */
    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Creates a login. Answers 201 with the new id.
     *
     * @param request the e-mail (valid address), password (not blank) and role (not null) of the account
     * @return the id of the new account
     * @throws EmailTakenException if the e-mail is already used (mapped to 409)
     */
    @PostMapping(InternalPaths.USERS)
    @ResponseStatus(HttpStatus.CREATED)
    public CreateUserResponse create(@Valid @RequestBody CreateUserRequest request) {
        UUID userId = userService.create(request.email(), request.password(), request.role());
        return new CreateUserResponse(userId);
    }

    /**
     * Deletes a login. Answers 204 even when the id is unknown.
     *
     * @param id the account id from the URL path
     */
    @DeleteMapping(InternalPaths.USERS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        userService.delete(id);
    }
}
