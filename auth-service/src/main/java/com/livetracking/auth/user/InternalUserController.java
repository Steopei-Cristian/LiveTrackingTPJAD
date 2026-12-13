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

@RestController
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping(InternalPaths.USERS)
    @ResponseStatus(HttpStatus.CREATED)
    public CreateUserResponse create(@Valid @RequestBody CreateUserRequest request) {
        UUID userId = userService.create(request.email(), request.password(), request.role());
        return new CreateUserResponse(userId);
    }

    @DeleteMapping(InternalPaths.USERS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        userService.delete(id);
    }
}
