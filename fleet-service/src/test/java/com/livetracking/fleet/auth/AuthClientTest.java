package com.livetracking.fleet.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.UpstreamException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(AuthClient.class)
class AuthClientTest {

    @Autowired
    private AuthClient authClient;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void createsALoginAndReturnsItsId() {
        UUID userId = UUID.randomUUID();
        server.expect(requestTo("http://localhost:8081/internal/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.email").value("driver@livetracking.test"))
                .andExpect(jsonPath("$.password").value("secret123"))
                .andExpect(jsonPath("$.role").value("DRIVER"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"userId\":\"" + userId + "\"}"));

        UUID returned = authClient.createDriverLogin("driver@livetracking.test", "secret123");

        assertThat(returned).isEqualTo(userId);
        server.verify();
    }

    @Test
    void turnsA409IntoAConflictWithAuthsMessage() {
        server.expect(requestTo("http://localhost:8081/internal/users"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":409,\"message\":\"A user with this email already exists.\"}"));

        assertThatThrownBy(() -> authClient.createDriverLogin("taken@livetracking.test", "secret123"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A user with this email already exists.");
        server.verify();
    }

    @Test
    void turnsA500IntoAnUpstreamError() {
        server.expect(requestTo("http://localhost:8081/internal/users"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThatThrownBy(() -> authClient.createDriverLogin("driver@livetracking.test", "secret123"))
                .isInstanceOf(UpstreamException.class)
                .hasMessage("The auth service could not be reached.");
        server.verify();
    }

    @Test
    void deletesALogin() {
        UUID userId = UUID.randomUUID();
        server.expect(requestTo("http://localhost:8081/internal/users/" + userId))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        authClient.deleteLogin(userId);

        server.verify();
    }
}
